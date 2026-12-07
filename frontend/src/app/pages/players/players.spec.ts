import {
  http,
  harness,
  setupPageTests,
  settle,
  text,
  signIn,
  max,
  serverError,
} from '../../testing/page-harness';

describe('player pages', () => {
  setupPageTests();

  it('player list searches when a name query parameter is set', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/players?name=max');
    http.expectOne('/api/groups/7/players/search?name=max').flush([]);
  });

  it('player list sorts by the sort query parameter', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/players?sort=avgCups');
    http.expectOne('/api/groups/7/players?sort=avgCups').flush([]);
  });

  it('player list links the players inside the group', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/players');
    http.expectOne('/api/groups/7/players').flush([max]);
    await settle();

    const link = (harness.routeNativeElement as HTMLElement).querySelector('.player-card')!;
    expect(link.getAttribute('href')).toBe('/g/7/players/1');
  });

  it('player details load the player of the group', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/players/1');
    http.expectOne('/api/groups/7/players/1').flush(max);
    await settle();

    expect(text()).toContain('Max');
  });

  it('player list survives a failing API call and says so', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/players');
    http.expectOne('/api/groups/7/players').flush(null, serverError);
    await settle();

    expect(text()).toContain('Die Spieler konnten nicht geladen werden.');
  });
});
