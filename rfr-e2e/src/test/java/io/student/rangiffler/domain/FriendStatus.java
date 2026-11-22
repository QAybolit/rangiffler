package io.student.rangiffler.domain;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The relation of a person to the signed-in user as a row of the People table shows it: the buttons the row has and whether it carries the Waiting chip.
 * The names are the values of the field friendStatus of the API, and NOT_FRIEND stands for the value that is absent.
 */
public enum FriendStatus {

    NOT_FRIEND(false, PeopleButton.ADD),
    FRIEND(false, PeopleButton.REMOVE),
    INVITATION_SENT(true, PeopleButton.CANCEL),
    INVITATION_RECEIVED(false, PeopleButton.ACCEPT, PeopleButton.DECLINE);

    private final boolean waiting;
    private final Set<PeopleButton> buttons;

    FriendStatus(boolean waiting, PeopleButton... buttons) {
        this.waiting = waiting;
        this.buttons = EnumSet.copyOf(List.of(buttons));
    }

    /**
     * Returns the buttons a row with this status must have.
     */
    public Set<PeopleButton> buttons() {
        return EnumSet.copyOf(buttons);
    }

    /**
     * Returns the buttons a row with this status must not have, that is every other button of the table.
     */
    public Set<PeopleButton> absentButtons() {
        return EnumSet.complementOf(EnumSet.copyOf(buttons));
    }

    /**
     * Tells whether a row with this status carries the Waiting chip.
     */
    public boolean waiting() {
        return waiting;
    }

    /**
     * Shows the name together with the labels of the buttons and the Waiting chip, which is what an Allure step needs.
     */
    @Override
    public String toString() {
        return name() + "[buttons=" + buttons.stream().map(PeopleButton::label).toList() + ", waiting=" + waiting + "]";
    }
}
