package com.mingle.service;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SubscriptionServiceImplTest {

    @Test
    public void upgradeChargesMoreWhenLessGoldTimeRemains() {
        int twoDaysRemaining = SubscriptionServiceImpl.calculateUpgradeAmount(24900, 14900, 30, 2);
        int thirtyDaysRemaining = SubscriptionServiceImpl.calculateUpgradeAmount(24900, 14900, 30, 30);

        assertEquals(23907, twoDaysRemaining);
        assertEquals(10000, thirtyDaysRemaining);
        org.junit.Assert.assertTrue(twoDaysRemaining > thirtyDaysRemaining);
    }

    @Test
    public void upgradeCreditCannotMakePaymentNegative() {
        assertEquals(0, SubscriptionServiceImpl.calculateUpgradeAmount(500, 1000, 30, 30));
    }
}