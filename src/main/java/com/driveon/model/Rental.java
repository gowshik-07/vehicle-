package com.driveon.model;

import java.math.BigDecimal;

/**
 * Abstraction Pillar: Defines core contract for all rental engagements.
 */
public interface Rental {

    /**
     * Calculates the total billable rental cost for this engagement.
     *
     * @return total rental cost
     */
    BigDecimal calculateRentalCost();

    /**
     * Calculates the billable duration units (hours or days) based on rental type.
     *
     * @return number of billable duration units
     */
    long calculateDuration();
}
