*** Settings ***
Library    Collections
Library    DateTime
Library    RequestsLibrary
Library    String

*** Variables ***
${BASE_URL}          %{BASE_URL=http://localhost:8080}
${TEST_PASSWORD}     Robot@1234
${ADMIN_EMAIL}       admin@test.com
${ADMIN_PASSWORD}    RobotAdmin@1234

*** Keywords ***
Create API Session
    Create Session    api    ${BASE_URL}

Create Test Email
    ${suffix}=    Generate Random String    16    [LOWER][NUMBERS]
    RETURN    robot-${suffix}@example.com

Register Test Patient
    ${email}=    Create Test Email
    ${payload}=    Create Dictionary
    ...    name=Robot Test Patient
    ...    email=${email}
    ...    password=${TEST_PASSWORD}
    POST On Session    api    /api/auth/register    json=${payload}    expected_status=201
    RETURN    ${email}

Login
    [Arguments]    ${email}    ${password}=${TEST_PASSWORD}
    ${payload}=    Create Dictionary    email=${email}    password=${password}
    ${response}=    POST On Session    api    /api/auth/login    json=${payload}    expected_status=200
    ${body}=    Set Variable    ${response.json()}
    ${token}=    Get From Dictionary    ${body}    token
    Should Not Be Empty    ${token}
    RETURN    ${token}
