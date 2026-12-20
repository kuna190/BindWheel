package pl.kuna.bindwheel;

/** Only leaves carry commands. A category can never dispatch text. */
sealed interface WheelItem permits Binding, Subwheel {
    String label();
    int icon();
    boolean empty();
}
