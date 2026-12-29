package org.telegram.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

import android.app.Instrumentation;
import android.content.Intent;
import android.view.View;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBarMenuItem;

import java.util.ArrayList;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

public class LoginActivityTest {
    @Test
    public void addAccountOpensLoginAndRefreshesMoreMenu() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(LaunchActivity.class.getName(), null, false);
        Intent intent = new Intent(instrumentation.getTargetContext(), LaunchActivity.class);
        instrumentation.getTargetContext().startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        LaunchActivity activity = (LaunchActivity) instrumentation.waitForMonitorWithTimeout(monitor, 10000);
        assertNotNull(activity);

        try {
            int account = UserConfig.MAX_ACCOUNT_COUNT - 1;
            while (account >= 0 && UserConfig.getInstance(account).isClientActivated()) {
                account--;
            }
            assumeTrue("Adding an account needs a free slot", account >= 0);

            int availableAccount = account;
            FutureTask<Void> check = new FutureTask<>(() -> {
                LoginActivity login = new LoginActivity(availableAccount);
                activity.presentFragment(login, false, true);
                assertNotNull(login.getFragmentView());
                ArrayList<View> matches = new ArrayList<>();
                login.getFragmentView().findViewsWithText(matches,
                        LocaleController.getString(R.string.AccDescrMoreOptions), View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
                assertEquals(1, matches.size());
                ActionBarMenuItem menu = (ActionBarMenuItem) matches.get(0);
                assertEquals(View.VISIBLE, menu.getVisibility());
                assertNotNull(menu.getIconView().getColorFilter());
                assertNotNull(menu.getBackground());

                menu.getIconView().clearColorFilter();
                login.onThemeColorsChanged();
                assertNotNull(menu.getIconView().getColorFilter());
            }, null);
            activity.runOnUiThread(check);
            check.get(10, TimeUnit.SECONDS);
        } finally {
            instrumentation.runOnMainSync(activity::finish);
        }
    }
}
