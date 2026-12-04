package me.havethacourage.justhearts.config;

/** Тип уведомления; {@link #key()} совпадает с ключами gain/lose в config.yml. */
public enum FeedbackType {
    GAIN("gain"),
    LOSE("lose");

    private final String key;

    FeedbackType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
