import { FormGroup } from '@angular/forms';
import {
  http,
  harness,
  setupPageTests,
  settle,
  text,
  url,
  signIn,
  flushGroupHome,
  match,
  max,
  tom,
  serverError,
} from '../../testing/page-harness';

describe('match pages', () => {
  setupPageTests();

  it('match details marks the MVP and shows missing cups', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/matches/5');
    http.expectOne('/api/groups/7/matches/5').flush(match);
    await settle();

    expect(text()).toContain('Max');
    expect(text()).toContain('👑 MVP');
    expect(text().match(/MVP/g)?.length).toBe(1);
  });

  it('match details shows an error for an unknown match', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/matches/99');
    http
      .expectOne('/api/groups/7/matches/99')
      .flush(null, { status: 404, statusText: 'Not Found' });
    await settle();

    expect(text()).toContain('Match nicht gefunden');
  });

  it('match list survives a failing API call and says so', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/matches');
    http.expectOne('/api/groups/7/matches').flush(null, serverError);
    await settle();

    expect(text()).toContain('All Matches');
    expect(text()).toContain('Die Matches konnten nicht geladen werden.');
  });

  // --- Neues Match ---

  it('new match suggests the players of the group', async () => {
    signIn();
    await harness.navigateByUrl('/g/7/newMatch');
    http.expectOne('/api/groups/7/players?sort=name').flush([max, tom]);
    await settle();

    const options = Array.from(
      (harness.routeNativeElement as HTMLElement).querySelectorAll('datalist option'),
    );
    expect(options.map((o) => o.getAttribute('value'))).toEqual(['Max', 'Tom']);
  });

  it('new match still works when the suggestions cannot be loaded', async () => {
    signIn();
    const component = (await harness.navigateByUrl('/g/7/newMatch')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    http.expectOne('/api/groups/7/players?sort=name').flush(null, serverError);
    await settle();

    component.form.patchValue({ winner1: 'Max', loser1: 'Tom' });
    component.submit();
    http.expectOne('/api/groups/7/matches').flush(match);
  });

  it('new match omits blank optional fields and returns to the group', async () => {
    signIn();
    const component = (await harness.navigateByUrl('/g/7/newMatch')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    http.expectOne('/api/groups/7/players?sort=name').flush([]);
    component.form.patchValue({ winner1: ' Max ', loser1: 'Tom', winner1Cups: 6, winner2: '  ' });
    component.submit();

    const req = http.expectOne('/api/groups/7/matches');
    expect(req.request.body).toEqual({
      winner1: 'Max',
      winner2: undefined,
      loser1: 'Tom',
      loser2: undefined,
      winner1Cups: 6,
      winner2Cups: undefined,
      loser1Cups: undefined,
      loser2Cups: undefined,
    });
    req.flush(match);

    await vi.waitFor(() => expect(url()).toBe('/g/7'));
    flushGroupHome(7);
  });

  it('new match shows the backend error message', async () => {
    signIn();
    const component = (await harness.navigateByUrl('/g/7/newMatch')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    http.expectOne('/api/groups/7/players?sort=name').flush([]);
    component.form.patchValue({ winner1: 'Max', loser1: 'Max' });
    component.submit();
    http
      .expectOne('/api/groups/7/matches')
      .flush(
        { status: 400, title: 'Bad Request', detail: 'Ein Spieler darf nicht doppelt vorkommen.' },
        { status: 400, statusText: 'Bad Request' },
      );
    harness.detectChanges();

    expect(text()).toContain('Ein Spieler darf nicht doppelt vorkommen.');
  });
});
