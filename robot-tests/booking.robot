*** Settings ***
Resource    resources/common.resource
Suite Setup    Create API Session

*** Test Cases ***
Patient Books, Cancels, And Doctor Sees Appointment
    ${admin_token}=    Login    ${ADMIN_EMAIL}    ${ADMIN_PASSWORD}
    ${admin_headers}=    Create Dictionary    Authorization=Bearer ${admin_token}

    ${specializations_response}=    GET On Session    api    /api/specializations    expected_status=200
    ${specializations}=    Set Variable    ${specializations_response.json()}
    ${specialization_id}=    Evaluate    next(s["id"] for s in $specializations if s["name"] == "Cardiology")

    ${doctor_email}=    Create Test Email
    ${doctor_payload}=    Create Dictionary
    ...    name=Robot Test Doctor
    ...    email=${doctor_email}
    ...    password=${TEST_PASSWORD}
    ...    specializationId=${specialization_id}
    ...    experienceYears=5
    ...    consultationFee=500.00
    ${doctor_response}=    POST On Session    api    /api/admin/doctors    headers=${admin_headers}    json=${doctor_payload}    expected_status=201
    ${doctor}=    Set Variable    ${doctor_response.json()}
    ${doctor_id}=    Get From Dictionary    ${doctor}    id

    ${doctor_token}=    Login    ${doctor_email}
    ${doctor_headers}=    Create Dictionary    Authorization=Bearer ${doctor_token}
    ${date}=    Get Current Date    result_format=%Y-%m-%d
    ${date}=    Add Time To Date    ${date}    1 day    result_format=%Y-%m-%d
    ${slot_minutes}=    Convert To Integer    30
    ${slots_payload}=    Create Dictionary
    ...    date=${date}
    ...    startTime=09:00
    ...    endTime=10:00
    ...    slotMinutes=${slot_minutes}
    ${slots_response}=    POST On Session    api    /api/doctor/slots    headers=${doctor_headers}    json=${slots_payload}    expected_status=201
    ${slots}=    Set Variable    ${slots_response.json()}
    ${slot}=    Get From List    ${slots}    0
    ${slot_id}=    Get From Dictionary    ${slot}    id

    ${patient_email}=    Register Test Patient
    ${patient_token}=    Login    ${patient_email}
    ${patient_headers}=    Create Dictionary    Authorization=Bearer ${patient_token}
    ${booking_payload}=    Create Dictionary    slotId=${slot_id}    reason=Robot booking test
    ${booking_response}=    POST On Session    api    /api/appointments    headers=${patient_headers}    json=${booking_payload}    expected_status=201
    ${booking}=    Set Variable    ${booking_response.json()}
    ${appointment_id}=    Get From Dictionary    ${booking}    id
    ${booking_status}=    Get From Dictionary    ${booking}    status
    Should Be Equal    ${booking_status}    BOOKED

    POST On Session    api    /api/appointments    headers=${patient_headers}    json=${booking_payload}    expected_status=409

    ${cancel_response}=    PUT On Session    api    /api/appointments/${appointment_id}/cancel    headers=${patient_headers}    expected_status=200
    ${cancelled}=    Set Variable    ${cancel_response.json()}
    ${cancel_status}=    Get From Dictionary    ${cancelled}    status
    Should Be Equal    ${cancel_status}    CANCELLED

    ${appointments_response}=    GET On Session    api    /api/doctor/appointments    headers=${doctor_headers}    expected_status=200
    ${appointments}=    Set Variable    ${appointments_response.json()}
    ${listed_status}=    Set Variable    ${EMPTY}
    FOR    ${appointment}    IN    @{appointments}
        ${listed_id}=    Get From Dictionary    ${appointment}    id
        IF    $listed_id == $appointment_id
            ${listed_status}=    Get From Dictionary    ${appointment}    status
        END
    END
    Should Be Equal    ${listed_status}    CANCELLED
