package pl.kuna.bindwheel;

/** Only leaves carry commands. A category can never dispatch text. */
interface WheelItem {
    String label();
    int icon();
    boolean empty();
}
