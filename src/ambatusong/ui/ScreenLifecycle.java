package ambatusong.ui;

/** Hook opsional untuk panel yang perlu tahu kapan ditampilkan / ditinggalkan. */
public interface ScreenLifecycle {

    default void onShow() {
    }

    default void onHide() {
    }
}
