package com.smets.model;

/**
 * Simple data holder for one row of a subscriptions table.
 * Used by DashboardServlet (and later subscriptions.jsp) to pass
 * subscription data to JSP pages for display.
 */
public class SubscriptionRow {
    public int id;
    public String serviceName;
    public String category;
    public String price;       // pre-formatted for display, e.g. "499.00 / mo"
    public String status;
    public String nextRenewal;
}