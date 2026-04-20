package com.periplustest.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

public class ProductPage extends BasePage {
    private String lastAddToCartAlert = "";
    private static final By BTN_ADD_TO_CART = By.cssSelector("button.btn-add-to-cart[onclick*='willAddtoCart'], button.btn-add-to-cart");
    private static final By BTN_PLUS_QTY    = By.cssSelector("div.button.plus button[data-type='plus'][name^='plus['], button[data-type='plus'].btn-number, button[data-type='plus'].btn-product-plus");
    private static final By INPUT_QTY       = By.cssSelector("input[name^='qty_'], input[name^='quantity['], input.input-number");
    private static final By PRELOADER       = By.cssSelector(".preloader");
    private static final By CART_BADGE      = By.cssSelector("#cart_total, #cart_total_mobile, #cart-total span, .cart-total, #nav-cart .quantity, .header-cart .count");
    private static final By INPUT_PRODUCT_ID = By.cssSelector("input[name='product_id']");

    public ProductPage(WebDriver driver) {
        super(driver);
        waitPresent(BTN_ADD_TO_CART);
    }

    public String getProductName() {
        String title = driver.getTitle();
        return title.contains(" | ") ? title.split(" \\| ")[0].trim() : title.trim();
    }

    public boolean isAddToCartEnabled() {
        List<WebElement> buttons = driver.findElements(BTN_ADD_TO_CART);
        if (buttons.isEmpty()) return false;

        WebElement btn = buttons.get(0);
        String disabled = btn.getAttribute("disabled");
        String ariaDisabled = btn.getAttribute("aria-disabled");
        String classes = btn.getAttribute("class");

        boolean classDisabled = classes != null && classes.toLowerCase().contains("disabled");
        return disabled == null && !"true".equalsIgnoreCase(ariaDisabled) && !classDisabled;
    }

    public void addToCart() {
        lastAddToCartAlert = "";
        waitInvisible(PRELOADER);
        int before = getCartBadgeCount();
        String productId = getProductId();
        WebElement btn = waitClickable(BTN_ADD_TO_CART);
        ((org.openqa.selenium.JavascriptExecutor) driver)
            .executeScript("arguments[0].scrollIntoView({block:'center'});", btn);

        try {
            btn.click();
        } catch (Exception e) {
            jsClick(btn);
        }

        String alertText = acceptAlertIfPresent();
        if (alertText.isBlank()) {
            alertText = waitAndAcceptAlert(3);
        }
        if (!alertText.isBlank()) {
            lastAddToCartAlert = alertText;
            System.out.println("[ADD_TO_CART ALERT] " + alertText);
        }

        boolean increasedAfterClick = waitForBadgeIncrease(before, 3);

        // Fallback to site function only when click path did not increase cart badge.
        if (!increasedAfterClick && productId != null && !productId.isBlank()) {
            try {
                ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                    "if (typeof willAddtoCart === 'function') { willAddtoCart(arguments[0]); }",
                    productId
                );
            } catch (Exception ignored) {
            }
        }

        try {
            waitInvisible(PRELOADER);
        } catch (Exception ignored) {
        }

        // Some products update cart badge asynchronously; wait briefly for increment.
        waitForBadgeIncrease(before, 8);

        int after = getCartBadgeCount();
        System.out.println("[ADD_TO_CART] badge before=" + before + " after=" + after);
    }

    public String getLastAddToCartAlert() {
        return lastAddToCartAlert;
    }

    public String triggerQtyLimitAlert() {
        WebElement plus = waitClickable(BTN_PLUS_QTY);
        clickPlusUsingOnclick(plus);

        String alertText = waitAndAcceptAlert(3);
        if (!alertText.isBlank()) {
            System.out.println("[PRODUCT QTY ALERT] " + alertText);
        }
        return alertText;
    }

    public String setLargeQuantityAndCaptureAlert(int targetQty) {
        waitInvisible(PRELOADER);
        WebElement input = waitVisible(INPUT_QTY);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
            "arguments[0].scrollIntoView({block:'center'});" +
            "arguments[0].focus();" +
            "arguments[0].value = arguments[1];" +
            "arguments[0].setAttribute('value', arguments[1]);" +
            "arguments[0].dispatchEvent(new Event('input', {bubbles:true}));" +
            "arguments[0].dispatchEvent(new KeyboardEvent('keyup', {bubbles:true}));" +
            "arguments[0].dispatchEvent(new Event('change', {bubbles:true}));" +
            "arguments[0].blur();",
            input,
            String.valueOf(targetQty)
        );

        String alertText = waitAndAcceptAlert(3);
        if (!alertText.isBlank()) {
            System.out.println("[PRODUCT QTY ALERT INPUT] " + alertText);
            return alertText;
        }

        // Fallback for products where validation occurs when pressing plus after input.
        return triggerQtyLimitAlert();
    }

    public void setQuantityOnProduct(int targetQty) {
        if (targetQty <= 1) return;

        int current = getProductQuantity();
        if (current < 1) current = 1;

        int guard = 0;
        while (current < targetQty && guard < 20) {
            WebElement plus = waitClickable(BTN_PLUS_QTY);
            clickPlusUsingOnclick(plus);
            current = getProductQuantity();
            guard++;
        }
        System.out.println("[PRODUCT QTY] target=" + targetQty + " actual=" + current);
    }

    public int setQuantityOnProductDirect(int targetQty) {
        waitInvisible(PRELOADER);
        WebElement input = waitVisible(INPUT_QTY);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
            "arguments[0].value = arguments[1];" +
            "arguments[0].setAttribute('value', arguments[1]);" +
            "arguments[0].focus();" +
            "arguments[0].dispatchEvent(new Event('input', {bubbles:true}));" +
            "arguments[0].dispatchEvent(new KeyboardEvent('keyup', {bubbles:true}));" +
            "arguments[0].dispatchEvent(new Event('change', {bubbles:true}));",
            input,
            String.valueOf(targetQty)
        );

        int actual = getProductQuantity();
        System.out.println("[PRODUCT QTY DIRECT] target=" + targetQty + " actual=" + actual);
        return actual;
    }

    private void clickPlusUsingOnclick(WebElement plusButton) {
        try {
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "var btn=arguments[0];" +
                "var oc=btn.getAttribute('onclick');" +
                "if(oc && oc.trim().length>0){ (new Function(oc)).call(btn); return true; }" +
                "btn.click(); return true;",
                plusButton
            );
        } catch (Exception e) {
            try {
                plusButton.click();
            } catch (Exception ex) {
                jsClick(plusButton);
            }
        }
    }

    public int getProductQuantity() {
        try {
            String value = waitVisible(INPUT_QTY).getAttribute("value");
            if (value == null || value.isBlank()) return -1;
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return -1;
        }
    }

    private boolean waitForBadgeIncrease(int before, int timeoutSeconds) {
        if (before < 0) return false;
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(timeoutSeconds))
                .until(d -> {
                    int after = getCartBadgeCount();
                    return after >= 0 && after > before;
                });
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String getProductId() {
        try {
            return waitPresent(INPUT_PRODUCT_ID).getAttribute("value");
        } catch (Exception e) {
            return "";
        }
    }

    private int getCartBadgeCount() {
        try {
            List<WebElement> badges = driver.findElements(CART_BADGE);
            for (WebElement badge : badges) {
                String text = badge.getText();
                if (text == null || text.isBlank()) continue;
                String num = text.replaceAll("[^0-9]", "");
                if (!num.isBlank()) return Integer.parseInt(num);
            }
        } catch (Exception ignored) {
        }
        return -1;
    }
}
