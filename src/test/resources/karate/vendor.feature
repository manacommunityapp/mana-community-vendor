Feature: Vendor VMS microservice bookings and dashboard RBAC

  Background:
    * url baseUrl

  Scenario: Unauthenticated vendor calls fail and dashboard enforces View Vendor Management permission
    * configure headers = null
    Given path '/api/vendor/bookings'
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/vendor/dashboard'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 403

    Given path '/api/vendor/dashboard'
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then match [200, 403] contains responseStatus
