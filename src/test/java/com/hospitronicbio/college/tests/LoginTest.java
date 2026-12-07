package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class LoginTest extends BaseTest {

    @Override
    protected boolean requiresAuthenticatedSession() {
        return false;
    }

    @Test(priority = 1, description = "Verify login page UI controls, password toggle, and Forgot Password modal")
    public void testLoginPageControlsAndForgotPasswordModal() {
        loginPage.open();
        if (loginPage.isLoggedIn()) {
            loginPage.logoutIfAuthenticated();
        }
        Assert.assertTrue(loginPage.isAtLoginPage(), "Login page should be displayed.");

        Assert.assertEquals(loginPage.getPasswordInputType(), "password", "Password should initially be masked.");
        loginPage.togglePasswordVisibility();
        Assert.assertEquals(loginPage.getPasswordInputType(), "text", "Password should become visible on toggle.");
        loginPage.togglePasswordVisibility();
        Assert.assertEquals(loginPage.getPasswordInputType(), "password", "Password should be masked again.");

        loginPage.openAndCloseForgotPasswordModal();
    }

    @Test(priority = 2, description = "Verify invalid credentials display an error alert")
    public void testInvalidLoginShowsError() {
        loginPage.open();
        if (loginPage.isLoggedIn()) {
            loginPage.logoutIfAuthenticated();
        }
        String err = loginPage.attemptInvalidLogin("invalid.user@example.com", "wrongpass123");
        Assert.assertFalse(err.isBlank(), "Error alert should appear for invalid credentials.");
    }

    @Test(priority = 3, description = "Verify College Admin login using Fill Credentials / configured credentials")
    public void testValidAdminLogin() {
        loginPage.open();
        loginPage.loginWithConfiguredCredentials();
        Assert.assertTrue(loginPage.isLoggedIn(), "User should be logged into the College Admin Portal.");
        Assert.assertTrue(sidebar.isSidebarVisible(), "Sidebar should be visible after successful login.");
    }
}
