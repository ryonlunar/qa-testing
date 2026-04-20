package com.periplustest.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {
    private static final String URL = "https://www.periplus.com/account/Your-Account";
    private static final By EMAIL    = By.cssSelector("input[name='email']");
    private static final By PASSWORD = By.id("ps");
    private static final By BTN_LOGIN = By.id("button-login");
    private static final By LOGGED_IN_INDICATOR = By.cssSelector(
        ".account-info, .logout, #logout, #nav-signin-text"
    );

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void login(String email, String password) {
        driver.get(URL);
        WebElement emailField = waitVisible(EMAIL);
        emailField.clear();
        emailField.sendKeys(email);
        WebElement passwordField = waitClickable(PASSWORD);
        passwordField.clear();
        passwordField.sendKeys(password);
        jsClick(waitClickable(BTN_LOGIN));
        wait.until(ExpectedConditions.or(
            ExpectedConditions.urlContains("/account"),
            ExpectedConditions.urlContains("/dashboard"),
            ExpectedConditions.presenceOfElementLocated(LOGGED_IN_INDICATOR)
        ));
    }
}
