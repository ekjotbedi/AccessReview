import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type Status = 'OPEN' | 'TO_FIX' | 'APPROVED' | 'FIXED';
export type Rule =
  | 'DISABLED_WITH_ACCESS'
  | 'ROLE_MISMATCH'
  | 'SERVICE_PASSWORD_OLD'
  | 'SERVICE_NO_OWNER'
  | 'INACTIVE';

export interface Finding {
  id: number;
  account: string;
  department: string;
  rule: Rule;
  item: string;
  status: Status;
  dueOn: string;
}

export interface Change {
  status: Status;
  changedBy: string;
  reason: string;
  changedOn: string;
}

@Injectable({ providedIn: 'root' })
export class ReviewApi {
  private readonly http = inject(HttpClient);

  findings() {
    return firstValueFrom(this.http.get<Finding[]>('/api/findings'));
  }

  history(id: number) {
    return firstValueFrom(this.http.get<Change[]>(`/api/findings/${id}/history`));
  }

  decide(id: number, keep: boolean, reviewer: string, reason: string) {
    const body = { keep, reviewer, reason };
    return firstValueFrom(this.http.post<Finding>(`/api/findings/${id}/decision`, body));
  }

  runImport() {
    return firstValueFrom(this.http.post('/api/imports', {}));
  }
}

/** The server explains expected problems. Anything else gets a general message. */
export function messageFrom(error: unknown): string {
  const explained = error instanceof HttpErrorResponse && error.error?.error;
  return typeof explained === 'string' ? explained : 'The server did not respond. Try again.';
}
