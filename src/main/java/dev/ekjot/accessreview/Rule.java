package dev.ekjot.accessreview;

/** The problems the app looks for, and how many days the team has to fix each one. */
public enum Rule {
  DISABLED_WITH_ACCESS(7),
  ROLE_MISMATCH(14),
  SERVICE_PASSWORD_OLD(14),
  SERVICE_NO_OWNER(30),
  INACTIVE(30);

  private final int daysToFix;

  Rule(int daysToFix) {
    this.daysToFix = daysToFix;
  }

  public int daysToFix() {
    return daysToFix;
  }
}
