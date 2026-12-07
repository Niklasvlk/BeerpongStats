import {
  http,
  harness,
  setupPageTests,
  settle,
  text,
  url,
  signIn,
  flushGroupHome,
  kumpels,
  uni,
  serverError,
} from '../testing/page-harness';

describe('guards', () => {
  setupPageTests();

  // --- Zugriff ---

  it('a non-member is sent to the group list after a fresh look at the memberships', async () => {
    signIn([kumpels]);

    const navigation = harness.navigateByUrl('/g/99');
    (await vi.waitFor(() => http.expectOne('/api/groups'))).flush([kumpels]);
    await navigation;
    // Die Gruppenliste lädt sich selbst nochmal
    http.expectOne('/api/groups').flush([kumpels]);
    await settle();

    expect(url()).toBe('/groups');
  });

  it('a group joined elsewhere is found by the fresh look', async () => {
    signIn([]);

    const navigation = harness.navigateByUrl('/g/7');
    (await vi.waitFor(() => http.expectOne('/api/groups'))).flush([kumpels]);
    await navigation;
    flushGroupHome(7);

    expect(url()).toBe('/g/7');
  });

  it('a failing membership check sends the user to the group list', async () => {
    signIn([]);

    const navigation = harness.navigateByUrl('/g/7');
    (await vi.waitFor(() => http.expectOne('/api/groups'))).flush(null, serverError);
    await navigation;
    http.expectOne('/api/groups').flush(null, serverError);
    await settle();

    expect(url()).toBe('/groups');
    expect(text()).toContain('Die Gruppen konnten nicht geladen werden.');
  });

  it('group pages redirect to the login with the way back while logged out', async () => {
    await harness.navigateByUrl('/g/7/matches');

    expect(url()).toBe('/login?returnUrl=%2Fg%2F7%2Fmatches');
  });

  it('profile and group list redirect to the login while logged out', async () => {
    await harness.navigateByUrl('/profile');
    expect(url()).toBe('/login?returnUrl=%2Fprofile');

    await harness.navigateByUrl('/groups');
    expect(url()).toBe('/login?returnUrl=%2Fgroups');
  });

  // --- Startseite ---

  it('the start page greets visitors who are not signed in', async () => {
    await harness.navigateByUrl('/');

    expect(url()).toBe('/');
    expect(text()).toContain('Register');
    expect(text()).toContain('Login');
  });

  it('the start page opens the only group of a signed-in user', async () => {
    signIn([kumpels]);

    await harness.navigateByUrl('/');
    flushGroupHome(7);

    expect(url()).toBe('/g/7');
  });

  it('the start page opens the group used last when there are several', async () => {
    localStorage.setItem('beerpong.lastGroupId', '8');
    signIn([kumpels, uni]);

    await harness.navigateByUrl('/');
    flushGroupHome(8);

    expect(url()).toBe('/g/8');
  });

  it('the start page asks which group when there are several and none was used last', async () => {
    signIn([kumpels, uni]);

    await harness.navigateByUrl('/');
    http.expectOne('/api/groups').flush([kumpels, uni]);
    await settle();

    expect(url()).toBe('/groups');
  });

  it('the start page leads a user without groups to the group list', async () => {
    signIn([]);

    await harness.navigateByUrl('/');
    http.expectOne('/api/groups').flush([]);
    await settle();

    expect(url()).toBe('/groups');
    expect(text()).toContain('Du bist noch in keiner Gruppe');
  });
});
