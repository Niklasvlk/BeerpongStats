import {
  http,
  harness,
  setupPageTests,
  settle,
  text,
  signIn,
  flushGroupHome,
  match,
  max,
  kumpels,
  uni,
  serverError,
} from '../../testing/page-harness';

describe('home page', () => {
  setupPageTests();

  it('home renders the leaderboard and recent matches of the group', async () => {
    signIn();
    await harness.navigateByUrl('/g/7');
    http.expectOne('/api/groups/7/leaderboard').flush([{ ...max, winRate: 0.5 }]);
    http.expectOne('/api/groups/7/matches/recent').flush([match]);
    await settle();

    expect(text()).toContain('Max');
    expect(text()).toContain('50.00%');
    expect(text()).toContain('Tom');
    const card = (harness.routeNativeElement as HTMLElement).querySelector('.match-card')!;
    expect(card.getAttribute('href')).toBe('/g/7/matches/5');
  });

  it('home survives failing API calls and says so', async () => {
    signIn();
    await harness.navigateByUrl('/g/7');
    http.expectOne('/api/groups/7/leaderboard').flush(null, serverError);
    http.expectOne('/api/groups/7/matches/recent').flush(null, serverError);
    await settle();

    expect(text()).toContain('Leaderboard');
    expect(text()).toContain('Das Leaderboard konnte nicht geladen werden.');
    expect(text()).toContain('Die letzten Matches konnten nicht geladen werden.');
  });

  it('switching to another group loads that group', async () => {
    signIn([kumpels, uni]);
    await harness.navigateByUrl('/g/7');
    flushGroupHome(7);

    await harness.navigateByUrl('/g/8');
    flushGroupHome(8);
  });
});
