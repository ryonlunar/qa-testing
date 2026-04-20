package com.periplustest;

import com.periplustest.pages.CartPage;
import com.periplustest.pages.LoginPage;
import com.periplustest.pages.ProductPage;
import com.periplustest.pages.SearchResultsPage;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.lang.reflect.Method;

public class PeriplusCartTest extends BaseTest {

    private LoginPage loginPage;
    private SearchResultsPage searchPage;
    private CartPage cartPage;

    @BeforeClass
    @Override
    public void setUp() {
        super.setUp();
        loginPage  = new LoginPage(driver);
        searchPage = new SearchResultsPage(driver);
        cartPage   = new CartPage(driver);

        driver.get("https://www.periplus.com/");
        loginPage.login(env("PERIPLUS_USER"), env("PERIPLUS_PASS"));
    }

    @BeforeMethod(alwaysRun = true)
    public void logTestStart(Method method) {
        System.out.println("\n========== RUNNING: " + method.getName() + " ==========");
    }

    @AfterMethod(alwaysRun = true)
    public void saveCartState(Method method, ITestResult result) {
        boolean alwaysSnapshot = Boolean.parseBoolean(System.getProperty("cart.snapshot.always", "false"));
        if (!alwaysSnapshot && result != null && result.isSuccess()) {
            return;
        }
        try {
            cartPage.open();
            String label = result != null && !result.isSuccess()
                ? "post-test failure snapshot after " + method.getName()
                : "post-test snapshot after " + method.getName();
            cartPage.saveSnapshot(label);
        } catch (Exception e) {
            System.out.println("[CART SNAPSHOT] skip after " + method.getName() + ": " + e.getMessage());
        }
    }

    private String term1() {
        return env("PERIPLUS_SEARCH_TERM");
    }

    private boolean shouldClearCartBeforeTest() {
        return Boolean.parseBoolean(System.getProperty("cart.clear.before", "true"));
    }

    private void clearCartIfEnabled(String testCaseId) {
        if (shouldClearCartBeforeTest()) {
            System.out.println("[CART RESET] enabled for " + testCaseId);
            cartPage.clearCart();
        } else {
            System.out.println("[CART RESET] skipped for " + testCaseId + " (default)");
        }
    }

    private ProductPage addSearchedProduct() {
        ProductPage product = searchPage.search(term1()).openFirstProduct();
        product.addToCart();
        return product;
    }

    private String term2Required() {
        String term2 = dotenv.get("PERIPLUS_SEARCH_TERM_2");
        if (term2 == null || term2.isBlank()) {
            throw new SkipException("PERIPLUS_SEARCH_TERM_2 not set - skipping multi-product scenario.");
        }
        if (term2.trim().equalsIgnoreCase(term1().trim())) {
            throw new SkipException("PERIPLUS_SEARCH_TERM_2 must be different from PERIPLUS_SEARCH_TERM.");
        }
        return term2;
    }

    // TC-01
    // Add from product page using plus button to qty=2, then verify cart qty=2.
    @Test(priority = 1)
    public void tc01AddFromProductPageQtyTwoShouldAppearAsTwoInCart() {
        clearCartIfEnabled("TC-01");
        ProductPage product = searchPage.search(term1()).openFirstProduct();
        String name = product.getProductName();

        product.setQuantityOnProduct(2);
        product.addToCart();

        cartPage.open();
        Assert.assertTrue(cartPage.waitForProductCountAtLeast(1, 15),
            "Cart still empty after adding qty=2 from product page.");
        Assert.assertTrue(cartPage.containsProduct(name),
            "Expected product is missing in cart.");
        Assert.assertEquals(cartPage.getQuantity(), 2,
            "Expected cart qty=2 after add from product page.");
    }

    // TC-02
    // Increase quantity from cart page and verify total price increases.
    @Test(priority = 2)
    public void tc02IncreaseCartQtyShouldIncreaseTotalPrice() {
        clearCartIfEnabled("TC-02");
        addSearchedProduct();

        cartPage.open();
        cartPage.logPriceSummary("TC-02 BEFORE");
        double before = cartPage.getGrandTotalFromTotalArea();
        if (before <= 0) {
            before = cartPage.getTotalPrice();
        }
        int currentQty = cartPage.getQuantity();
        int targetQty = currentQty > 0 ? currentQty + 1 : 2;

        boolean updated = cartPage.tryUpdateQuantity(targetQty);
        String firstAlert = cartPage.getLastAlertMessage();

        // Some products are capped to 1 item. Retry with secondary keyword before failing.
        if (!updated && firstAlert.toLowerCase().contains("maximum value")) {
            String term2 = term2Required();
            clearCartIfEnabled("TC-02-RETRY");
            searchPage.search(term2).openFirstProduct().addToCart();

            cartPage.open();
            cartPage.logPriceSummary("TC-02 RETRY BEFORE");
            before = cartPage.getGrandTotalFromTotalArea();
            if (before <= 0) {
                before = cartPage.getTotalPrice();
            }
            currentQty = cartPage.getQuantity();
            targetQty = currentQty > 0 ? currentQty + 1 : 2;
            updated = cartPage.tryUpdateQuantity(targetQty);
        }

        if (!updated && cartPage.getLastAlertMessage().toLowerCase().contains("maximum value")) {
            throw new SkipException("Selected product(s) are max-qty limited by site: " + cartPage.getLastAlertMessage());
        }

        cartPage.logPriceSummary("TC-02 AFTER");
        double after = cartPage.getGrandTotalFromTotalArea();
        if (after <= 0) {
            after = cartPage.getTotalPrice();
        }
        int finalQty = cartPage.getQuantity();

        Assert.assertEquals(finalQty, targetQty,
            "Quantity in cart did not update as expected.");
        Assert.assertTrue(before > 0 && after > 0,
            "Total price unreadable. before=" + before + " after=" + after);

        double unitPrice = before / Math.max(1, currentQty);
        double expectedAfter = unitPrice * finalQty;
        double tolerance = Math.max(1.0, expectedAfter * 0.05);

        Assert.assertTrue(after > before,
            "Total price did not increase after increasing quantity. before=" + before + " after=" + after);
        Assert.assertTrue(Math.abs(after - expectedAfter) <= tolerance,
            "TC-02 total mismatch. expected~=" + expectedAfter + " actual=" + after + " tolerance=" + tolerance);
    }

    // TC-03
    // Empty cart must not allow checkout action.
    @Test(priority = 3)
    public void tc03EmptyCartShouldNotAllowCheckout() {
        clearCartIfEnabled("TC-03");
        cartPage.open();

        Assert.assertTrue(cartPage.isEmpty(), "Cart must be empty for this scenario.");
        Assert.assertFalse(cartPage.checkoutButtonVisible(),
            "Checkout button should not be available when cart is empty.");
    }

    // TC-04
    // With multiple products in cart, changing quantity must update total price.
    @Test(priority = 4)
    public void tc04MultipleProductsQtyChangeShouldUpdateTotalPrice() {
        clearCartIfEnabled("TC-04");
        String term2 = term2Required();

        searchPage.search(term1()).openFirstProduct().addToCart();
        searchPage.search(term2).openFirstProduct().addToCart();

        cartPage.open();
        Assert.assertTrue(cartPage.waitForProductCountAtLeast(2, 15),
            "Expected at least 2 products in cart for multi-product scenario.");

        double before = cartPage.getTotalPrice();
        int currentQty = cartPage.getQuantity();
        int targetQty = currentQty > 0 ? currentQty + 1 : 2;

        boolean updated = cartPage.tryUpdateQuantity(targetQty);
        if (!updated && cartPage.getLastAlertMessage().toLowerCase().contains("maximum value")) {
            throw new SkipException("One of multi-products is max-qty limited by site: " + cartPage.getLastAlertMessage());
        }
        double after = cartPage.getTotalPrice();
        Assert.assertTrue(after > before,
            "Total price did not increase after updating quantity in multi-product cart. before="
                + before + " after=" + after);
    }

    // TC-05
    // Decrease quantity and validate total decreases with correct recalculation.
    @Test(priority = 5)
    public void tc05QuantityChangeShouldRecalculateTotalCorrectly() {
        clearCartIfEnabled("TC-05");
        addSearchedProduct();

        cartPage.open();
        int initialQty = cartPage.getQuantity();
        int raisedQty = initialQty >= 2 ? initialQty : 2;

        if (initialQty < 2) {
            boolean raised = cartPage.tryUpdateQuantity(2);
            if (!raised && cartPage.getLastAlertMessage().toLowerCase().contains("maximum value")) {
                throw new SkipException("Cannot prepare decrease scenario due to max limit: " + cartPage.getLastAlertMessage());
            }
            raisedQty = cartPage.getQuantity();
        }

        cartPage.logPriceSummary("TC-05 BEFORE");
        double beforeTotal = cartPage.getGrandTotalFromTotalArea();
        if (beforeTotal <= 0) {
            beforeTotal = cartPage.getTotalPrice();
        }
        int beforeQty = cartPage.getQuantity();
        int targetQty = 1;

        boolean updated = cartPage.tryUpdateQuantity(targetQty);
        if (!updated && cartPage.getLastAlertMessage().toLowerCase().contains("maximum value")) {
            throw new SkipException("Qty increment blocked by site max limit: " + cartPage.getLastAlertMessage());
        }

        double afterTotal = cartPage.getGrandTotalFromTotalArea();
        if (afterTotal <= 0) {
            afterTotal = cartPage.getTotalPrice();
        }
        cartPage.logPriceSummary("TC-05 AFTER");
        int afterQty = cartPage.getQuantity();

        Assert.assertTrue(beforeTotal > 0 && afterTotal > 0,
            "Total price unreadable. before=" + beforeTotal + " after=" + afterTotal);
        Assert.assertEquals(afterQty, targetQty,
            "Quantity did not update to target.");

        double unitPrice = beforeTotal / Math.max(1, beforeQty);
        double expectedAfter = unitPrice * afterQty;
        double tolerance = Math.max(1.0, expectedAfter * 0.05);

        Assert.assertTrue(afterTotal < beforeTotal,
            "Total did not decrease. before=" + beforeTotal + " after=" + afterTotal + " preparedQty=" + raisedQty);
        Assert.assertTrue(Math.abs(afterTotal - expectedAfter) <= tolerance,
            "Total change mismatch. expected~=" + expectedAfter + " actual=" + afterTotal + " tolerance=" + tolerance);
    }

    // TC-06
    // From non-empty cart proceed to checkout page.
    @Test(priority = 6)
    public void tc06ProceedToCheckoutFromCart() {
        clearCartIfEnabled("TC-06");
        addSearchedProduct();

        cartPage.open();
        Assert.assertTrue(cartPage.checkoutButtonVisible(),
            "Checkout button not found in non-empty cart.");
        cartPage.proceedToCheckout();

        String url = driver.getCurrentUrl();
        Assert.assertTrue(
            url.contains("checkout") || url.contains("address") || url.contains("confirm"),
            "Did not navigate to checkout. URL=" + url);
    }

    // TC-07
    // Excessive quantity should trigger max-value alert on product page and not be accepted as 999.
    @Test(priority = 7)
    public void tc07ExcessiveQuantityShouldNotBeAccepted() {
        cartPage.clearCart();
        ProductPage product = searchPage.search(term1()).openFirstProduct();

        int requestedQty = 999;
        String qtyAlert = product.setLargeQuantityAndCaptureAlert(requestedQty);
        int productQtyAfterInput = product.getProductQuantity();
        product.addToCart();
        String addAlert = product.getLastAddToCartAlert();

        cartPage.open();
        int cartCount = cartPage.getProductCount();
        int cartQty = cartCount > 0 ? cartPage.getQuantity() : 0;
        boolean inputReadable = productQtyAfterInput > 0;
        String qtyAlertLower = qtyAlert == null ? "" : qtyAlert.toLowerCase();
        boolean rejectedByQtyAlert = qtyAlertLower.contains("maximum value")
            || qtyAlertLower.contains("maximum")
            || qtyAlertLower.contains("max")
            || qtyAlertLower.contains("sorry");
        String alertLower = addAlert == null ? "" : addAlert.toLowerCase();
        boolean rejectedByAlert = alertLower.contains("maximum")
            || alertLower.contains("max")
            || alertLower.contains("invalid")
            || alertLower.contains("sorry");
        boolean rejectedByInputSanitization = inputReadable && productQtyAfterInput < requestedQty;
        boolean rejectedByCartSanitization = cartCount > 0 && cartQty > 0 && cartQty < requestedQty;

        System.out.println("[TC-07] requestedQty=" + requestedQty
            + " productQtyAfterInput=" + productQtyAfterInput
            + " qtyAlert='" + qtyAlert + "'"
            + " cartCount=" + cartCount
            + " cartQty=" + cartQty
            + " alert='" + addAlert + "'");

        Assert.assertTrue(rejectedByQtyAlert,
            "Expected max-value alert during quantity update, but none captured. qtyAlert='" + qtyAlert + "'");
        Assert.assertTrue(rejectedByInputSanitization || rejectedByAlert || rejectedByCartSanitization,
            "Qty 999 appears to be accepted without limitation after alert. productQtyAfterInput=" + productQtyAfterInput
                + " cartQty=" + cartQty + " addAlert='" + addAlert + "'");
        Assert.assertNotEquals(cartQty, requestedQty,
            "Cart should not keep quantity 999.");
    }
}
