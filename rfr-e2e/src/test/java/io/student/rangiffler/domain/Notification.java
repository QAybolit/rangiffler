package io.student.rangiffler.domain;

public enum Notification {

    INVITATION_SENT("Invitation sent"),
    INVITATION_NOT_SENT("Can not send invitation"),
    INVITATION_ACCEPTED("Invitation accepted"),
    INVITATION_DECLINED("Invitation declined"),
    FRIEND_DELETED("Friend deleted"),
    INVITATION_CANCELLED("Invitation cancelled"),
    PHOTO_DELETED("Post deleted"),
    PROFILE_UPDATED("Your profile is successfully updated"),
    REGISTERED("Congratulations! You've registered!"),
    BAD_CREDENTIALS("Bad credentials"),
    IMAGE_NOT_UPLOADED("Please upload an image");

    private final String text;

    Notification(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }

    @Override
    public String toString() {
        return name() + "[text='" + text + "']";
    }
}
