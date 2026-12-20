"""Build BindWheel ports using JDK 25 and Python 3.10+ without installing a game.
All game dependencies are compile-only. Use --fetch to populate the local cache.
"""
import argparse, hashlib, io, json, lzma, os, re, shutil, subprocess, sys, tempfile, urllib.request, zipfile
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
P = Path(__file__).resolve().parent
ROOT = P.parent
BUILD = ROOT/'build/ports'
CACHE = BUILD/'cache'
RES = ROOT/'src/main/resources'
DEST = BUILD/'dist'
VERSION = '1.3.0-beta.1'
FORGE = {'1.8.9':'1.8.9-11.15.1.2318-1.8.9', '1.12.2':'1.12.2-14.23.5.2815'}
FABRIC = {'1.20.1':'0.92.12','1.21.1':'0.116.14','1.21.4':'0.119.4','1.21.11':'0.141.4',
          '26.1.2':'0.154.2','26.2':'0.160.0','26.3':'0.162.0','26.4.1':'0.170.0'}
VERSIONS = [*FORGE,*FABRIC]
JDK = Path(os.environ['JAVA_HOME'])/'bin' if os.environ.get('JAVA_HOME') else None
JAVA = JDK/'java' if JDK else 'java'
JAVAC = JDK/'javac' if JDK else 'javac'
LOCK = json.loads((P/'dependencies.json').read_text(encoding='utf-8'))

def write(f,s):
    f.parent.mkdir(parents=True,exist_ok=True)
    f.write_text(s,encoding='utf-8',newline='\n')

def sha(f):
    return hashlib.sha256(f.read_bytes()).hexdigest()

def dependency(name,fetch):
    path = CACHE/name
    info = LOCK[name]
    if not path.exists():
        if not fetch:
            raise RuntimeError(f'Missing {name}. Run again with --fetch to download dependencies.')
        print('Downloading',name,flush=True)
        with urllib.request.urlopen(info['url'],timeout=90) as r:
            data = r.read()
        if hashlib.sha256(data).hexdigest()!=info['sha256']:
            raise ValueError('Dependency checksum mismatch: '+name)
        path.write_bytes(data)
    if sha(path)!=info['sha256']:
        raise ValueError('Local dependency checksum mismatch: '+name)

def jars(*names):
    return [CACHE/(n+'.jar') for n in names]

def cp(paths):
    return os.pathsep.join(map(str, paths))

def compile_java(files,classes,classpath,level):
    classes.mkdir(exist_ok=True,parents=True)
    subprocess.run([JAVAC,'-encoding','UTF-8','-proc:none','-Xlint:-options','--release',str(level),
                    '-cp',cp(classpath),'-d',classes,*files],check=True)

def build_tools():
    asm = jars('asm-9.10.1','asm-tree-9.10.1','asm-commons-9.10.1')
    tools = BUILD/'tools'
    compile_java([P/'tools/CompileApi.java'],tools,asm,21)
    return cp([tools,*asm])

def api(version,run,asmcp):
    client = CACHE/f'client-{version}.jar'
    if version.startswith('26.'):
        return [client]
    if version in FORGE:
        forge = CACHE/f'forge-{FORGE[version]}-universal.jar'
        with zipfile.ZipFile(forge) as z:
            mapping = lzma.decompress(z.read(f'deobfuscation_data-{version}.lzma'))
        sources = [client,forge]
    else:
        with zipfile.ZipFile(CACHE/f'intermediary-{version}.jar') as z:
            mapping = z.read('mappings/mappings.tiny')
        sources = [client]
    path = run/'mapping'
    path.write_bytes(mapping)
    result=[]
    for src in sources:
        name = 'api-'+src.name
        dest = BUILD/'signatures'/name
        dest.parent.mkdir(parents=True,exist_ok=True)
        stamp = dest.with_suffix('.sha256')
        key = sha(src)+sha(path)+sha(P/'tools/CompileApi.java')
        if not dest.is_file() or not stamp.is_file() or stamp.read_text()!=key:
            subprocess.run([JAVA,'-Xmx650m','-cp',asmcp,'CompileApi',path,src,run/name],check=True)
            (run/name).replace(dest)
            write(stamp,key)
        result.append(dest)
    return result

def template(path,version):
    keep = [True]
    lines = []
    for line in path.read_text(encoding='utf-8').splitlines():
        if line.startswith('//if '):
            keep.append(version in line[5:].split())
        elif line == '//else':
            keep[-1] = not keep[-1]
        elif line == '//end':
            keep.pop()
        elif all(keep):
            lines.append(line)
    assert keep == [True]
    return '\n'.join(lines)+'\n'

def json_bytes(data):
    return (json.dumps(data,indent=2,ensure_ascii=False)+'\n').encode()

def assemble(path,entries):
    with zipfile.ZipFile(path,'w') as archive:
        for name,content in sorted(entries.items()):
            assert name.startswith(('pl/kuna/bindwheel/','assets/bindwheel/')) or name in (
                'META-INF/MANIFEST.MF','LICENSE','mcmod.info','pack.mcmeta','fabric.mod.json')
            zi=zipfile.ZipInfo(name,(2026,1,1,0,0,0))
            zi.create_system=3
            zi.external_attr=0o644<<16
            archive.writestr(zi,content,compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(path) as z:
        if z.testzip() is not None: raise ValueError('Invalid mod archive')
        assert 'pl/kuna/bindwheel/BindWheelClient.class' in z.namelist()

def build(version,asmcp):
    legacy=version in FORGE
    modern=version.startswith('26.')
    level=8 if legacy else 25 if modern else 17 if version=='1.20.1' else 21
    loader='forge' if legacy else 'fabric'
    gs={'1.8.9':'2.2.4','1.12.2':'2.8.0','1.20.1':'2.10.1','1.21.1':'2.10.1',
        '1.21.4':'2.11.0','1.21.11':'2.13.2','26.1.2':'2.13.2','26.2':'2.14.0',
        '26.3':'2.14.0','26.4.1':'2.14.0'}[version]
    run=Path(tempfile.mkdtemp(prefix=version+'-',dir=BUILD))
    print('Building',version,loader,flush=True)
    deps=api(version,run,asmcp)+jars('gson-'+gs,'guava-33.3.1-jre')
    folder=P/('forge' if legacy else 'fabric26' if modern else 'intermediary')
    src=list((P/'common').glob('*.java'))+list(folder.glob('*.java'))
    for t in folder.glob('*.java.in'):
        path=run/t.stem
        write(path,template(t,version))
        src.append(path)
    resources={f.relative_to(RES).as_posix():f.read_bytes() for f in RES.rglob('*') if f.is_file() and f.name!='fabric.mod.json'}
    resources['META-INF/MANIFEST.MF']=b'Manifest-Version: 1.0\r\n\r\n'
    manifest=json.loads((RES/'fabric.mod.json').read_text(encoding='utf-8'))
    manifest['version']=VERSION+'+mc'+version
    if legacy:
        deps+=jars('lwjgl-2.9.4-nightly-20150209')
        target=run/'Target.java'
        write(target, 'package pl.kuna.bindwheel;\nfinal class Target {\n'
              f'    static final String VERSION = "{VERSION}+mc{version}";\n'
              f'    static final String RANGE = "[{version}]";\n'
              f'    static final int COMMAND_LIMIT = {100 if version=="1.8.9" else 256};\n}}\n')
        src.append(target)
        resources['mcmod.info']=json_bytes([dict(modid='bindwheel',name='BindWheel',version=manifest['version'],
                description=manifest['description'],mcversion=version,authorList=['kuna190'],logoFile=manifest['icon'],
                url='https://github.com/kuna190/BindWheel',dependencies=[])])
        resources['pack.mcmeta']=json_bytes({'pack':{'pack_format':1 if version=='1.8.9' else 3,'description':'BindWheel'}})
        for k in list(resources):
            if k.endswith('.json') and '/lang/' in k:
                entries=json.loads(resources[k])
                language=k.split('/')[-1][:-5]
                if version=='1.8.9':
                    language=language[:3]+language[3:].upper()
                resources['assets/bindwheel/lang/'+language+'.lang']=(''.join(f'{key}={value}\n' for key,value in entries.items() if key.startswith('key.'))).encode()
    else:
        lwjgl='3.4.1' if modern else '3.3.3'
        window_api = 'lwjgl-sdl-3.4.3' if version in ('26.3','26.4.1') else 'lwjgl-glfw-'+lwjgl
        deps+=jars('lwjgl-'+lwjgl,window_api,'fabric-loader-0.19.5','joml-'+('1.10.9' if modern else '1.10.8'),
                   'brigadier-1.3.10','datafixerupper-'+('10.0.21' if modern else '8.0.16'),'fastutil-8.5.15','slf4j-api-2.0.16','authlib-7.0.61')
        with zipfile.ZipFile(CACHE/f'fabric-api-{FABRIC[version]}+{version}.jar') as z:
            api_meta=json.loads(z.read('fabric.mod.json'))
            for name in z.namelist():
                if re.match(r'META-INF/jars/fabric-(api-base|key-binding-api-v1|key-mapping-api-v1|lifecycle-events-v1)-.*\.jar$',name):
                    path=run/Path(name).name
                    path.write_bytes(z.read(name))
                    deps.append(path)
        manifest['entrypoints'].pop('modmenu')
        manifest.pop('suggests')
        manifest['depends']={'fabricloader':api_meta['depends']['fabricloader'],'minecraft':version,'java':'>='+str(level),'fabric-api':'*'}
        resources['fabric.mod.json']=json_bytes(manifest)
    classes=run/'classes'
    compile_java(sorted(src),classes,deps,level)
    suite=run/'tests'
    compile_java([P/'tests/PanelTest.java'],suite,[classes,*deps],17)
    subprocess.run([JAVA,'-Dfile.encoding=UTF-8','-cp',cp([suite,classes,RES,*deps]),'pl.kuna.bindwheel.PanelTest',version],check=True)
    for f in classes.rglob('*.class'):
        content=f.read_bytes()
        assert int.from_bytes(content[6:8],'big') == level+44
        resources[f.relative_to(classes).as_posix()]=content
    result=DEST/f'BindWheel-{VERSION}-{loader}-mc{version}.jar'
    assemble(run/result.name,resources)
    (run/result.name).replace(result)
    print('OK',result.name,sha(result),flush=True)

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--fetch',action='store_true',help='Download missing compile dependencies from their publishers')
    parser.add_argument('targets',nargs='*',help=', '.join(VERSIONS))
    opts=parser.parse_args()
    targets=opts.targets or VERSIONS
    if not set(targets)<=set(VERSIONS): parser.error('Unsupported target')
    CACHE.mkdir(parents=True,exist_ok=True)
    DEST.mkdir(parents=True,exist_ok=True)
    with ThreadPoolExecutor(max_workers=3) as pool:
        list(pool.map(lambda name:dependency(name,opts.fetch),LOCK))
    asmcp=build_tools()
    core=Path(tempfile.mkdtemp(prefix='core-',dir=BUILD))
    compile_java([*(P/'common').glob('*.java'),ROOT/'src/test/java/pl/kuna/bindwheel/WheelTest.java'],
                 core,jars('gson-2.11.0'),17)
    subprocess.run([JAVA,'-Dfile.encoding=UTF-8','-cp',cp([core,RES,*jars('gson-2.11.0')]),'pl.kuna.bindwheel.WheelTest'],check=True)
    failed=[]
    for v in targets:
        try: build(v,asmcp)
        except subprocess.CalledProcessError:
            failed.append(v)
            print('FAILED',v,flush=True)
    if failed: sys.exit('Build failed for '+', '.join(failed))

if __name__=='__main__': main()
