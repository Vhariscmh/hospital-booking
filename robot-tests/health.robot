*** Settings ***
Resource    resources/common.resource
Suite Setup    Create API Session

*** Test Cases ***
Health Endpoint Is Available
    ${response}=    GET On Session    api    /api/health    expected_status=200
    Should Be Equal As Strings    ${response.text}    Hospital booking API is running
