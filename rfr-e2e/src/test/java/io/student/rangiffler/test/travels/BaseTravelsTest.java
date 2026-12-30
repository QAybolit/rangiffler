package io.student.rangiffler.test.travels;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.test.BaseWebTest;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.WelcomePage;

/**
 * Base class for the tests of the travels feed: logs in as the test user and opens the feed.
 */
abstract class BaseTravelsTest extends BaseWebTest {

    MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
