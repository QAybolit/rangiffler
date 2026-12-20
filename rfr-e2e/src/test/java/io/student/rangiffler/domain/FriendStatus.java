package io.student.rangiffler.domain;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The relation of a person to the signed-in user as a row of the People table shows it: the buttons the row has and whether it carries the Waiting chip.
 * The names are the values of the field friendStatus of the API, and NOT_FRIEND stands for the value that is absent.
 */
public enum FriendStatus {

    NOT_FRIEND(false, PeopleAction.ADD),
    FRIEND(false, PeopleAction.REMOVE),
    INVITATION_SENT(true, PeopleAction.CANCEL),
    INVITATION_RECEIVED(false, PeopleAction.ACCEPT, PeopleAction.DECLINE);

    private final boolean waiting;
    private final Set<PeopleAction> buttons;

    FriendStatus(boolean waiting, PeopleAction... buttons) {
        this.waiting = waiting;
        this.buttons = EnumSet.copyOf(List.of(buttons));
    }

    /**
     * Returns the buttons a row with this status must have.
     */
    public Set<PeopleAction> buttons() {
        return EnumSet.copyOf(buttons);
    }

    /**
     * Returns the buttons a row with this status must not have, that is every other button of the table.
     */
    public Set<PeopleAction> absentButtons() {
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
        return name() + "[buttons=" + buttons.stream().map(PeopleAction::label).toList() + ", waiting=" + waiting + "]";
    }
}
