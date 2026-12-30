@login
Feature: Signing in

  Background:
    Given the login screen is shown

  @happy
  Scenario: Sign in with valid credentials
    When I enter the email "alice@example.com"
    And I enter the password "wonderland"
    And I submit the form
    Then I see the greeting "Welcome, Alice"

  @sad
  Scenario: Sign in with an invalid password
    When I enter the email "alice@example.com"
    And I enter the password "nope"
    And I submit the form
    Then I see the error "Invalid credentials"

  Scenario Outline: Sign in as different users
    When I enter the email "<email>"
    And I enter the password "<password>"
    And I submit the form
    Then I see the greeting "<greeting>"

    Examples:
      | email             | password   | greeting       |
      | alice@example.com | wonderland | Welcome, Alice |
      | bob@example.com   | builder    | Welcome, Bob   |
