package dev.ekjot.accessreview;

/** A problem seen in one import. The item is the group involved, or empty when it is the whole account. */
public record Issue(String account, String department, Rule rule, String item) {}
