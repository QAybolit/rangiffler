package io.student.rangiffler.test.people;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("People")
@Feature("All People tab")
@UiTest
class LoadingPeopleTest extends BasePeopleTest {

    @Test
    @DisplayName("All People tab shows the loader while GetPeople is pending and the users once it is released")
    void shouldShowLoaderWhileGetPeopleIsPending(@User(friends = 1) TestUser user, GqlStubs stubs) {
        HeldOperation held = stubs.hold("GetPeople");
        PeoplePage people = openPeople(user)
                .openAllPeople()
                .shouldBeLoading();
        held.release();
        people.shouldNotBeLoading()
                .search(user.friends().getFirst().username())
                .shouldHaveUsers(user.friends().getFirst().username());
    }
}
