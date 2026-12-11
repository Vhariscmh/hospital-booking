*** Settings ***
Resource    resources/common.resource
Suite Setup    Create API Session

*** Test Cases ***
Register Patient
    ${email}=    Create Test Email
    ${payload}=    Create Dictionary
    ...    name=Robot Test Patient
    ...    email=${email}
    ...    password=${TEST_PASSWORD}
    ${response}=    POST On Session    api    /api/auth/register    json=${payload}    expected_status=201
    ${body}=    Set Variable    ${response.json()}
    ${role}=    Get From Dictionary    ${body}    role
    Should Be Equal    ${role}    PATIENT

Duplicate Email Is Rejected
    ${email}=    Create Test Email
    ${payload}=    Create Dictionary
    ...    name=Robot Test Patient
    ...    email=${email}
    ...    password=${TEST_PASSWORD}
    POST On Session    api    /api/auth/register    json=${payload}    expected_status=201
    POST On Session    api    /api/auth/register    json=${payload}    expected_status=409

Missing Name Is Rejected
    ${email}=    Create Test Email
    ${payload}=    Create Dictionary
    ...    name=${EMPTY}
    ...    email=${email}
    ...    password=${TEST_PASSWORD}
    POST On Session    api    /api/auth/register    json=${payload}    expected_status=400

Login Returns JWT
    ${email}=    Register Test Patient
    ${token}=    Login    ${email}
    Should Not Be Empty    ${token}

Authenticated User Can Read Profile
    ${email}=    Register Test Patient
    ${token}=    Login    ${email}
    ${headers}=    Create Dictionary    Authorization=Bearer ${token}
    ${response}=    GET On Session    api    /api/me    headers=${headers}    expected_status=200
    ${body}=    Set Variable    ${response.json()}
    ${profile_email}=    Get From Dictionary    ${body}    email
    ${roles}=    Get From Dictionary    ${body}    roles
    ${role}=    Get From List    ${roles}    0
    Should Be Equal    ${profile_email}    ${email}
    Should Be Equal    ${role}    ROLE_PATIENT

Profile Requires Authentication
    GET On Session    api    /api/me    expected_status=401
