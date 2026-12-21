package org.audux.kornichon.samples.login

/**
 * The sample feature, embedded as a Kotlin string for now. A feature-embedding Gradle plugin
 * comes later.
 */
public const val LOGIN_FEATURE: String = """
@login
Feature: Signing in

  Background:
    Given the login screen is shown

  @happy
  Scenario: Sign in with valid credentials
    When I enter the email "Alice"
    And I enter the password "wonderland"
    And I submit the form
    Then I see the greeting "Welcome, Alice"

  @sad
  Scenario: Sign in with an invalid password
    When I enter the email "Alice"
    And I enter the password "nope"
    And I submit the form
    Then I see the error "Invalid credentials"

  Scenario Outline: Sign in as different users
    When I enter the email "<email>"
    And I enter the password "<password>"
    And I submit the form
    Then I see the greeting "<greeting>"

    Examples:
      | email | password   | greeting        |
      | Alice | wonderland | Welcome, Alice  |
      | Bob   | builder    | Welcome, Bob    |
"""
