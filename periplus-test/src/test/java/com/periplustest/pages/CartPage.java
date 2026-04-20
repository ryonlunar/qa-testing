package com.periplustest.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CartPage extends BasePage {
    public static final String URL = "https://www.periplus.com/checkout/cart";
    private String lastAlertMessage = "";

    private static final By ROW_PRODUCT    = By.cssSelector(".row-cart-product");
    private static final By PRODUCT_NAME   = By.cssSelector(".product-name");
    private static final By PRODUCT_IMAGE  = By.cssSelector(".row-cart-product img");
    private static final By PRODUCT_PRICE  = By.id("sub_total");
    private static final By PRICE_ROWS     = By.cssSelector(".total-amount .right ul li");
    private static final By QTY_INPUT      = By.cssSelector("input[id^='qty_']");
    private static final By BTN_UPDATE     = By.cssSelector("button[title='Update'], button.btn-update, button.btn-cart-update, button[name*='update'], button[onclick*='update']");
    private static final By BTN_REMOVE     = By.cssSelector(".btn-cart-remove");
    private static final By BTN_CHECKOUT   = By.cssSelector("div.button5 a");
    private static final By CART_BADGE     = By.cssSelector("#cart-total span, .cart-total, #nav-cart .quantity, .header-cart .count");
    private static final By PRELOADER      = By.cssSelector(".preloader");
    private static final By CART_READY     = By.cssSelector("#content, .row-cart-product, .btn-cart-remove, .button5 a, .cart-empty");
    private static final By ROW_NAME       = By.cssSelector(".product-name");
    private static final By ROW_QTY        = By.cssSelector("input[id^='qty_']");

    private static final Path SNAPSHOT_FILE = Paths.get("target", "cart-snapshot.log");
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public CartPage(WebDriver driver) {
        super(driver);
    }

    public CartPage open() {
        // Clear blocking JS alert from prior action before any navigation command.
        acceptAlertIfPresent();
        driver.get(URL);
        waitForCartLoaded();
        observeDelay();
        return this;
    }

    public String getLastAlertMessage() {
        return lastAlertMessage;
    }

    public void saveSnapshot(String label) {
        List<WebElement> rows = driver.findElements(ROW_PRODUCT);
        List<String> lines = new ArrayList<>();
        lines.add("[" + LocalDateTime.now().format(TS_FORMAT) + "] " + label);
        lines.add("URL=" + driver.getCurrentUrl());
        lines.add("ROW_COUNT=" + rows.size());

        if (rows.isEmpty()) {
            lines.add("ITEMS=(empty)");
        } else {
            for (int i = 0; i < rows.size(); i++) {
                WebElement row = rows.get(i);
                String name = safeText(row, ROW_NAME, "(no-name)");
                String qty = safeAttr(row, ROW_QTY, "value", "(no-qty)");
                lines.add("ITEM[" + (i + 1) + "] name=" + name + " | qty=" + qty);
            }
        }

        lines.add("SUBTOTAL=" + getSubTotalTextSafe());
        lines.add("---");

        try {
            Files.createDirectories(SNAPSHOT_FILE.getParent());
            Files.write(SNAPSHOT_FILE, lines, StandardCharsets.UTF_8,
                Files.exists(SNAPSHOT_FILE)
                    ? java.nio.file.StandardOpenOption.APPEND
                    : java.nio.file.StandardOpenOption.CREATE);
            System.out.println("[CART SNAPSHOT] saved to " + SNAPSHOT_FILE + " | " + label);
            for (String line : lines) {
                System.out.println("[CART] " + line);
            }
        } catch (IOException e) {
            System.out.println("[CART SNAPSHOT] failed to save: " + e.getMessage());
        }
    }

    private String safeText(WebElement root, By locator, String fallback) {
        try {
            return root.findElement(locator).getText().trim();
        } catch (Exception e) {
            return fallback;
        }
    }

    private String safeAttr(WebElement root, By locator, String attr, String fallback) {
        try {
            String value = root.findElement(locator).getAttribute(attr);
            return value == null || value.isBlank() ? fallback : value.trim();
        } catch (Exception e) {
            return fallback;
        }
    }

    private String getSubTotalTextSafe() {
        try {
            return waitVisible(PRODUCT_PRICE).getText().trim();
        } catch (Exception e) {
            return "(not-found)";
        }
    }

    private void waitForCartLoaded() {
        wait.until(ExpectedConditions.urlContains("/checkout/cart"));
        wait.until(d -> "complete".equals(
            ((JavascriptExecutor) d).executeScript("return document.readyState"))
        );
        try {
            waitInvisible(PRELOADER);
        } catch (Exception ignored) {
            // Some pages do not render preloader; continue with readiness anchor.
        }
        wait.until(d -> !d.findElements(CART_READY).isEmpty());
    }

    private void observeDelay() {
        String ms = System.getProperty("cart.observe.ms", "1000");
        try {
            Thread.sleep(Long.parseLong(ms));
        } catch (Exception ignored) {
        }
    }

    public boolean isEmpty() {
        return driver.findElements(ROW_PRODUCT).isEmpty();
    }

    public int getProductCount() {
        return driver.findElements(ROW_PRODUCT).size();
    }

    public boolean waitForProductCountAtLeast(int minCount, int timeoutSeconds) {
        long deadline = System.currentTimeMillis() + (timeoutSeconds * 1000L);
        while (System.currentTimeMillis() < deadline) {
            try {
                waitForCartLoaded();
                if (driver.findElements(ROW_PRODUCT).size() >= minCount) {
                    return true;
                }
                Thread.sleep(1200);
                driver.navigate().refresh();
            } catch (Exception ignored) {
                // Retry until timeout to handle delayed cart sync.
            }
        }
        return false;
    }

    public boolean containsProduct(String keyword) {
        String key = keyword.length() > 30 ? keyword.substring(0, 30) : keyword;
        try {
            String text = waitPresent(PRODUCT_NAME).getText().trim();
            return text.contains(key) || driver.getPageSource().contains(key);
        } catch (Exception e) {
            return driver.getPageSource().contains(key);
        }
    }

    public String getProductNameText() {
        return waitPresent(PRODUCT_NAME).getText().trim();
    }

    public boolean hasProductImage() {
        return !driver.findElements(PRODUCT_IMAGE).isEmpty();
    }

    public boolean hasProductPrice() {
        return !driver.findElements(PRODUCT_PRICE).isEmpty();
    }

    public int getQuantity() {
        try {
            return Integer.parseInt(waitVisible(QTY_INPUT).getAttribute("value").trim());
        } catch (Exception e) {
            return -1;
        }
    }

    public CartPage updateQuantity(int qty) {
        tryUpdateQuantity(qty);
        return this;
    }

    public boolean tryUpdateQuantity(int qty) {
        lastAlertMessage = "";
        waitForCartLoaded();
        WebElement input = waitVisible(QTY_INPUT);

        // Set value + fire input/change to match site listeners.
        ((JavascriptExecutor) driver).executeScript(
            "arguments[0].value = arguments[1];" +
            "arguments[0].dispatchEvent(new Event('input', {bubbles:true}));" +
            "arguments[0].dispatchEvent(new Event('change', {bubbles:true}));",
            input,
            String.valueOf(qty)
        );

        try {
            jsClick(waitClickable(BTN_UPDATE));
        } catch (Exception e) {
            try {
                input.submit();
            } catch (Exception ignored) {
            }
        }

        String alertText = acceptAlertIfPresent();
        if (!alertText.isBlank()) {
            lastAlertMessage = alertText;
            System.out.println("[CART ALERT] " + alertText);
        }

        try {
            Thread.sleep(1500);
        } catch (InterruptedException ignored) {}
        driver.navigate().refresh();
        waitForCartLoaded();
        return getQuantity() == qty;
    }

    public CartPage removeFirstProduct() {
        waitForCartLoaded();
        jsClick(waitClickable(BTN_REMOVE));
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        driver.navigate().refresh();
        waitForCartLoaded();
        return this;
    }

    public CartPage clearCart() {
        open();
        List<WebElement> removes = driver.findElements(BTN_REMOVE);
        while (!removes.isEmpty()) {
            jsClick(removes.get(0));
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            driver.navigate().refresh();
            waitForCartLoaded();
            removes = driver.findElements(BTN_REMOVE);
        }
        return this;
    }

    public String getCartBadgeText() {
        try {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(CART_BADGE))
                       .getText().trim();
        } catch (Exception e) {
            return "0";
        }
    }

    public boolean checkoutButtonVisible() {
        return !driver.findElements(BTN_CHECKOUT).isEmpty();
    }

    public void proceedToCheckout() {
        jsClick(waitClickable(BTN_CHECKOUT));
    }

    public double getTotalPrice() {
        try {
            List<WebElement> prices = driver.findElements(PRODUCT_PRICE);
            if (prices.isEmpty()) return -1;
            String text = prices.get(prices.size() - 1).getText()
                .replaceAll("[^0-9.,]", "")
                .replace(",", "");
            return Double.parseDouble(text);
        } catch (Exception e) {
            return -1;
        }
    }

    public String getPriceSummaryText() {
        try {
            List<WebElement> rows = driver.findElements(PRICE_ROWS);
            if (rows.isEmpty()) {
                return "(price summary not found)";
            }

            List<String> parts = new ArrayList<>();
            for (WebElement row : rows) {
                String text = row.getText();
                if (text != null && !text.isBlank()) {
                    parts.add(text.trim());
                }
            }
            return parts.isEmpty() ? "(price summary empty)" : String.join(" | ", parts);
        } catch (Exception e) {
            return "(price summary unreadable: " + e.getMessage() + ")";
        }
    }

    public double getSubtotalFromTotalArea() {
        return getTotalAreaPriceByLabel("Sub-Total");
    }

    public double getGrandTotalFromTotalArea() {
        return getTotalAreaPriceByLabel("Total");
    }

    public void logPriceSummary(String label) {
        double subtotal = getSubtotalFromTotalArea();
        double grandTotal = getGrandTotalFromTotalArea();
        System.out.println("[CART PRICE] " + label + " | subtotal=" + subtotal + " total=" + grandTotal);
        System.out.println("[CART PRICE] " + label + " | raw=" + getPriceSummaryText());
    }

    private double getTotalAreaPriceByLabel(String label) {
        try {
            List<WebElement> rows = driver.findElements(PRICE_ROWS);
            for (WebElement row : rows) {
                String rowText = row.getText();
                if (rowText == null || rowText.isBlank()) {
                    continue;
                }
                if (!rowText.toLowerCase().startsWith(label.toLowerCase())) {
                    continue;
                }
                WebElement span = row.findElement(By.cssSelector("span"));
                return parseCurrencyToDouble(span.getText());
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private double parseCurrencyToDouble(String text) {
        if (text == null || text.isBlank()) {
            return -1;
        }
        try {
            String normalized = text.replaceAll("[^0-9.,]", "").replace(",", "");
            if (normalized.isBlank()) {
                return -1;
            }
            return Double.parseDouble(normalized);
        } catch (Exception e) {
            return -1;
        }
    }
}
