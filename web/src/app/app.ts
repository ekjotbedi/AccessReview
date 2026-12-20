import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Change, Finding, ReviewApi, Status, messageFrom } from './review-api';

const STATUS_NAMES: Record<Status, string> = {
  OPEN: 'Needs review',
  TO_FIX: 'Remove access',
  APPROVED: 'Approved',
  FIXED: 'Fixed',
};

@Component({
  selector: 'app-root',
  imports: [FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(ReviewApi);

  protected readonly statuses = Object.keys(STATUS_NAMES) as Status[];
  protected readonly names = STATUS_NAMES;
  protected readonly findings = signal<Finding[]>([]);
  protected readonly status = signal<Status>('OPEN');
  protected readonly selected = signal<number | null>(null);
  protected readonly history = signal<Change[]>([]);
  protected readonly error = signal('');
  protected readonly shown = computed(() =>
    this.findings().filter((finding) => finding.status === this.status()),
  );
  protected reviewer = '';
  protected reason = '';

  constructor() {
    this.load();
  }

  protected count(status: Status): number {
    return this.findings().filter((finding) => finding.status === status).length;
  }

  protected show(status: Status): void {
    this.status.set(status);
    this.selected.set(null);
    this.error.set('');
  }

  protected describe({ rule, item }: Finding): string {
    switch (rule) {
      case 'DISABLED_WITH_ACCESS':
        return `Account is disabled but still belongs to ${item}`;
      case 'ROLE_MISMATCH':
        return `Belongs to ${item}, which this role does not need`;
      case 'SERVICE_PASSWORD_OLD':
        return 'Service account password is over 90 days old';
      case 'SERVICE_NO_OWNER':
        return 'Service account has no owner';
      case 'INACTIVE':
        return 'Nobody has signed in for over 90 days';
    }
  }

  protected isLate(finding: Finding): boolean {
    const today = new Date().toLocaleDateString('en-CA');
    return finding.status !== 'FIXED' && finding.status !== 'APPROVED' && finding.dueOn < today;
  }

  protected select(finding: Finding): Promise<void> {
    if (this.selected() === finding.id) {
      this.selected.set(null);
      return Promise.resolve();
    }
    this.reason = '';
    return this.attempt(async () => {
      this.history.set(await this.api.history(finding.id));
      this.selected.set(finding.id);
    });
  }

  protected decide(finding: Finding, keep: boolean): Promise<void> {
    return this.attempt(async () => {
      await this.api.decide(finding.id, keep, this.reviewer, this.reason);
      this.findings.set(await this.api.findings());
      this.selected.set(null);
    });
  }

  protected runImport(): Promise<void> {
    return this.attempt(async () => {
      await this.api.runImport();
      this.findings.set(await this.api.findings());
    });
  }

  private load(): Promise<void> {
    return this.attempt(async () => this.findings.set(await this.api.findings()));
  }

  private async attempt(action: () => Promise<void>): Promise<void> {
    this.error.set('');
    try {
      await action();
    } catch (error) {
      this.error.set(messageFrom(error));
    }
  }
}
