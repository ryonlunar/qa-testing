package com.periplustest.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class SearchResultsPage extends BasePage {
    private static final String HOME_URL   = "https://www.periplus.com/";
    private static final By SEARCH_BOX    = By.cssSelector("#filter_name_desktop");
    private static final By PRODUCT_CARD  = By.cssSelector(".single-product");
    private static final By FIRST_LINK    = By.cssSelector(".single-product .product-img a");
    private static final By PRELOADER     = By.cssSelector(".preloader");

    public SearchResultsPage(WebDriver driver) {
        super(driver);
    }

    public SearchResultsPage search(String term) {
        System.out.println("[SEARCH] keyword=" + term);
        ensureSearchReady();
        try {
            WebElement box = waitClickable(SEARCH_BOX);
            box.clear();
            box.sendKeys(term);
            box.sendKeys(Keys.ENTER);
        } catch (ElementNotInteractableException e) {
            driver.get(HOME_URL);
            ensureSearchReady();
            WebElement box = waitClickable(SEARCH_BOX);
            box.clear();
            box.sendKeys(term);
            box.sendKeys(Keys.ENTER);
        }
        waitPresent(PRODUCT_CARD);
        return this;
    }

    private void ensureSearchReady() {
        driver.get(HOME_URL);
        wait.until(d -> "complete".equals(
            ((JavascriptExecutor) d).executeScript("return document.readyState"))
        );
        try {
            waitInvisible(PRELOADER);
        } catch (Exception ignored) {
        }
        waitClickable(SEARCH_BOX);
    }

    public ProductPage openFirstProduct() {
        waitInvisible(PRELOADER);
        String href = waitPresent(FIRST_LINK).getAttribute("href");
        driver.get(href);
        return new ProductPage(driver);
    }
}
