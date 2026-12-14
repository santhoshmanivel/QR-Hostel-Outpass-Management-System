package com.hostel.outpass.service;

/** Machine-readable outcome of validating a scanned QR token. */
public enum GateCode {
    OK_OUT,
    OK_IN,
    NOT_APPROVED,
    REJECTED,
    CANCELLED,
    REVOKED,
    EXPIRED,
    TOO_EARLY,
    ALREADY_COMPLETED,
    UNKNOWN_TOKEN,
    INVALID_FORMAT,
    ACCOUNT_INACTIVE,
    STALE_ACTION
}
