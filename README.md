# Periplus Shopping Cart Automation Test

Automated test for Periplus online store shopping cart functionality using Java, Selenium, and TestNG.

## Step 1 - Test Case Components

A well-constructed test case should include these components:

1. Test Case ID: unique identifier (example: TC-01)
2. Title: short name of what is tested
3. Objective: purpose of the test
4. Preconditions: required starting state
5. Test Data: input data used in execution
6. Test Steps: ordered execution steps
7. Expected Result: expected system behavior
8. Postconditions: expected end state after execution
9. Priority: importance level (High/Medium/Low)
10. Actual Result and Status: execution outcome (Pass/Fail) with evidence

### Example of Well-Constructed Test Case

| Test Case ID | Title | Objective | Preconditions | Test Data | Steps | Expected Result | Postconditions | Priority |
|--------------|-------|-----------|---------------|-----------|-------|-----------------|----------------|----------|
| TC-EX-01 | Add one product to cart after login | Verify user can add one product to cart successfully | 1. User account is registered and active<br>2. Product is available for purchase | 1. Email: valid test account email<br>2. Password: valid account password<br>3. Search keyword: harry potter | 1. Open Google Chrome<br>2. Navigate to https://www.periplus.com/<br>3. Login using valid credentials<br>4. Search product using keyword harry potter<br>5. Open the first product from search result<br>6. Click Add to Cart<br>7. Open cart page | 1. Login is successful<br>2. Product is added to cart<br>3. Cart contains selected product with quantity 1 | Cart contains one added item | High |

## Test Cases

| TC ID | Title | Preconditions | Steps | Expected Result | Priority |
|-------|-------|---------------|-------|-----------------|----------|
| TC-01 | Add from product page with qty 2 | Logged in, product available | 1. Search product 2. Open product page 3. Click plus (+) until qty=2 4. Click "Add to Cart" 5. Open cart | Product appears in cart with quantity exactly 2 | High |
| TC-02 | Increase cart quantity and validate total change | Logged in, cart has >=1 product | 1. Add product 2. Open cart 3. Increase quantity in cart 4. Check before/after total | Total price increases and recalculates correctly after quantity increment | High |
| TC-03 | Empty cart cannot checkout | Logged in | 1. Ensure cart empty 2. Open cart | Checkout button is not visible/available | High |
| TC-04 | Multiple products qty change updates total | Logged in, 2 search terms available | 1. Add product A 2. Add product B 3. Open cart 4. Change quantity in cart 5. Check total | Total price increases after quantity change | High |
| TC-05 | Decrease quantity and validate total recalculation | Logged in, cart has >=1 product | 1. Add product 2. Open cart 3. Ensure qty >=2 4. Decrease quantity to 1 5. Compare before vs after total | Total decreases and recalculates correctly after quantity reduction | High |
| TC-06 | Proceed to checkout from non-empty cart | Logged in, cart has >=1 product | 1. Add product 2. Open cart 3. Click checkout | Navigates to checkout/address/confirm page | High |
| TC-07 | Reject excessive quantity input (e.g. 999) | Logged in, product available | 1. Open product 2. Input qty 999 and trigger update/blur 3. Verify max-value alert appears 4. Add to cart 5. Check cart qty | Max-value alert appears on qty update and final cart qty is not 999 | High |

## Execution Order

The execution order is fixed and follows the table order above:

1. TC-01
2. TC-02
3. TC-03
4. TC-04
5. TC-05
6. TC-06
7. TC-07

## Prerequisites

- Java 11+
- Maven 3.6+
- Google Chrome installed
- Registered Periplus account at https://www.periplus.com/

ChromeDriver is downloaded automatically by WebDriverManager.

## Configuration

Edit .env in the project root:

PERIPLUS_USER=youremail@gmail.com
PERIPLUS_PASS=yourpassword
PERIPLUS_SEARCH_TERM=harry potter
PERIPLUS_SEARCH_TERM_2=lord of the rings

Required variables:

- PERIPLUS_USER
- PERIPLUS_PASS
- PERIPLUS_SEARCH_TERM
- PERIPLUS_SEARCH_TERM_2

## Run

Go to the test project directory first:

```bash
cd periplus-test
```

### Windows PowerShell

Run all test cases:

```bash
mvn --% test -DsuiteXmlFile=testng-all.xml
```

Run single case (method-specific):

```bash
mvn --% test -Dtest=PeriplusCartTest#tc01AddFromProductPageQtyTwoShouldAppearAsTwoInCart

# Examples
mvn --% test -Dtest=PeriplusCartTest#tc01AddFromProductPageQtyTwoShouldAppearAsTwoInCart
mvn --% test -Dtest=PeriplusCartTest#tc02IncreaseCartQtyShouldIncreaseTotalPrice
mvn --% test -Dtest=PeriplusCartTest#tc03EmptyCartShouldNotAllowCheckout
mvn --% test -Dtest=PeriplusCartTest#tc04MultipleProductsQtyChangeShouldUpdateTotalPrice
mvn --% test -Dtest=PeriplusCartTest#tc05QuantityChangeShouldRecalculateTotalCorrectly
mvn --% test -Dtest=PeriplusCartTest#tc06ProceedToCheckoutFromCart
mvn --% test -Dtest=PeriplusCartTest#tc07ExcessiveQuantityShouldNotBeAccepted
```

### Ubuntu / Linux (bash)

Run all test cases:

```bash
mvn test -DsuiteXmlFile=testng-all.xml
```

Run single case (method-specific). Note: quote the `-Dtest` value because `#` is a comment marker in bash.

```bash
mvn test "-Dtest=PeriplusCartTest#tc01AddFromProductPageQtyTwoShouldAppearAsTwoInCart"
```

### macOS (zsh/bash)

Run all test cases:

```bash
mvn test -DsuiteXmlFile=testng-all.xml
```

Run single case (method-specific). Use quotes for the same `#` reason.

```bash
mvn test "-Dtest=PeriplusCartTest#tc01AddFromProductPageQtyTwoShouldAppearAsTwoInCart"
```

Optional flags:

```bash
-Dcart.clear.before=true|false
-Dcart.snapshot.always=true|false
```

## Execution Result (Latest)

| Date | Command | Tests Run | Failures | Errors | Skipped | Status | Notes |
|------|---------|-----------|----------|--------|---------|--------|-------|
| 2026-04-20 | `mvn --% test -DsuiteXmlFile=testng-all.xml` | 7 | 0 | 0 | 0 | PASS | Result can vary if product stock, site behavior, or account data changes. |

## Artifacts

- Cart snapshots: target/cart-snapshot.log
- Test reports: target/surefire-reports
