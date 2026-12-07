// Gemeinsames Setup der Seitentests: echte Routen, gemocktes HTTP
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { afterEach, beforeEach } from 'vitest';
import { AuthApi } from '../api/auth-api';
import { Group, Match, Player } from '../api/models';
import { routes } from '../app.routes';

export const match: Match = {
  id: 5,
  winner1: { id: 1, name: 'Max' },
  winner2: null,
  loser1: { id: 2, name: 'Tom' },
  loser2: null,
  winner1Cups: 6,
  winner2Cups: null,
  loser1Cups: 3,
  loser2Cups: null,
  mvpCups: 6,
  playedAt: '2026-01-01T12:00:00',
};

export const max: Player = {
  id: 1,
  name: 'Max',
  wins: 0,
  losses: 0,
  winRate: 0,
  avgCups: 0,
  createdAt: '2026-01-01T12:00:00Z',
};
export const tom: Player = { ...max, id: 2, name: 'Tom' };

export const kumpels: Group = {
  id: 7,
  name: 'Kumpels',
  role: 'ADMIN',
  playerId: 1,
  wins: 3,
  losses: 1,
  winRate: 0.75,
  avgCups: 4.5,
  memberCount: 3,
};
export const uni: Group = { ...kumpels, id: 8, name: 'Uni', role: 'MEMBER' };

export const serverError = { status: 500, statusText: 'Server Error' };

export let http: HttpTestingController;
export let harness: RouterTestingHarness;

// Am Anfang eines describe-Blocks aufrufen
export function setupPageTests(): void {
  beforeEach(async () => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => http.verify());
}

export const settle = async () => {
  await harness.fixture.whenStable();
  harness.detectChanges();
};
export const text = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';
export const url = () => TestBed.inject(Router).url;

export const signIn = (groups: Group[] = [kumpels]) => {
  TestBed.inject(AuthApi).login('Max', '1234').subscribe();
  http.expectOne('/api/auth/login').flush({ id: 1, username: 'Max' });
  http.expectOne('/api/groups').flush(groups);
};

// Die Startseite einer Gruppe lädt Leaderboard und letzte Matches
export const flushGroupHome = (groupId: number) => {
  http.expectOne(`/api/groups/${groupId}/leaderboard`).flush([]);
  http.expectOne(`/api/groups/${groupId}/matches/recent`).flush([]);
};
