package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.component.PeopleTable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
class PeopleVisualTest extends BasePeopleTest {

    @Nested
    @Theme(Theme.Mode.LIGHT)
    @DisplayName("Light theme")
    class Light extends Screenshots {

        Light() {
            super(Theme.Mode.LIGHT);
        }
    }

    @Nested
    @Theme(Theme.Mode.DARK)
    @DisplayName("Dark theme")
    class Dark extends Screenshots {

        Dark() {
            super(Theme.Mode.DARK);
        }
    }

    @Epic("People")
    @Feature("People visual")
    abstract class Screenshots {

        private final Theme.Mode theme;

        Screenshots(Theme.Mode theme) {
            this.theme = theme;
        }

        @Test
        @DisplayName("Friends table looks as its baseline")
        void friendsMatchBaseline(Page page, GqlStubs stubs, @User TestUser user) {
            stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
            openPeople(page, user)
                    .openFriends()
                    .shouldHaveUsers("gql_stub_friend");
            new PeopleTable(page).checkThatScreenshot("people-friends-" + theme);
        }
    }
}
