package dev.toxi.aurionGo.feature.player;

public record HideSettings(
    boolean hideJoinLeaveMessages,
    boolean hideAfkMessages,
    boolean spyEnabled,
    boolean hideNametag,
    int chatColorCode,
    boolean chatItalic
) {
    public static final HideSettings DEFAULT = new HideSettings(
        false,
        false,
        false,
        false,
        0,
        false
    );

    public HideSettings withHideJoinLeaveMessages(boolean value) {
        return new HideSettings(
            value,
            this.hideAfkMessages,
            this.spyEnabled,
            this.hideNametag,
            this.chatColorCode,
            this.chatItalic
        );
    }

    public HideSettings withHideAfkMessages(boolean value) {
        return new HideSettings(
            this.hideJoinLeaveMessages,
            value,
            this.spyEnabled,
            this.hideNametag,
            this.chatColorCode,
            this.chatItalic
        );
    }

    public HideSettings withSpyEnabled(boolean value) {
        return new HideSettings(
            this.hideJoinLeaveMessages,
            this.hideAfkMessages,
            value,
            this.hideNametag,
            this.chatColorCode,
            this.chatItalic
        );
    }

    public HideSettings withHideNametag(boolean value) {
        return new HideSettings(
            this.hideJoinLeaveMessages,
            this.hideAfkMessages,
            this.spyEnabled,
            value,
            this.chatColorCode,
            this.chatItalic
        );
    }

    public HideSettings withChatColorCode(int value) {
        return new HideSettings(
            this.hideJoinLeaveMessages,
            this.hideAfkMessages,
            this.spyEnabled,
            this.hideNametag,
            value,
            this.chatItalic
        );
    }

    public HideSettings withChatItalic(boolean value) {
        return new HideSettings(
            this.hideJoinLeaveMessages,
            this.hideAfkMessages,
            this.spyEnabled,
            this.hideNametag,
            this.chatColorCode,
            value
        );
    }
}
