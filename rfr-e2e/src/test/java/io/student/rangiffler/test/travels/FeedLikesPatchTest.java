package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.test.BaseWebTest;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadLocalRandom;

@Epic("Travels")
@Feature("Feed patch")
@UiTest
class FeedLikesPatchTest extends BaseWebTest {

    @Test
    @DisplayName("A patched number of likes stays on its own card and the neighbour keeps its real number")
    void patchedLikesStayOnTheirCard(GqlStubs stubs, @User TestUser user) {
        int likes = ThreadLocalRandom.current()
                .ints(11, 9973)
                .filter(value -> value % 10 != 0)
                .findFirst()
                .orElseThrow();
        stubs.shouldPatchBody(
                "GetFeed",
                "$.data.feed.photos.edges[?(@.node.description == '" + MockPhoto.PARIS.description() + "')].node.likes.total",
                likes
        );
        MyTravelsPage feed = openFeed(user);
        feed.photo(MockPhoto.PARIS.description()).checkThatLikes(likes);
        feed.photo(MockPhoto.NEW_YORK.description()).checkThatLikes(MockPhoto.NEW_YORK.likes());
    }

    private MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
