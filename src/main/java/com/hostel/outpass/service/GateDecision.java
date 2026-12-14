package com.hostel.outpass.service;

import com.hostel.outpass.model.GateEvent;

/**
 * Result of the gate rules.
 *
 * @param valid   true when a gate event may be recorded
 * @param code    machine-readable reason
 * @param action  OUT or IN when valid, otherwise null
 * @param late    true for a valid IN recorded after the expected return time
 * @param message human readable explanation shown to security staff
 */
public record GateDecision(boolean valid, GateCode code, GateEvent action, boolean late, String message) {

    static GateDecision invalid(GateCode code, String message) {
        return new GateDecision(false, code, null, false, message);
    }
}
