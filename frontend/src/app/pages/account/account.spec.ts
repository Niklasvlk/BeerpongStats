import { TestBed } from '@angular/core/testing';
import { FormGroup } from '@angular/forms';
import { AuthApi } from '../../api/auth-api';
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
} from '../../testing/page-harness';

describe('account pages', () => {
  setupPageTests();

  // --- Login und Registrierung ---

  const fillAndSubmit = (component: unknown, value: Record<string, string>) => {
    const page = component as { form: FormGroup; submit(): void };
    page.form.patchValue(value);
    page.submit();
  };

  it('login returns to the page the user came from', async () => {
    const component = await harness.navigateByUrl('/login?returnUrl=%2Fg%2F7%2Fmatches');
    fillAndSubmit(component, { username: ' Max ', password: '1234' });

    const login = http.expectOne('/api/auth/login');
    expect(login.request.body).toEqual({ username: 'Max', password: '1234' });
    login.flush({ id: 1, username: 'Max' });
    http.expectOne('/api/groups').flush([kumpels]);

    await vi.waitFor(() => expect(url()).toBe('/g/7/matches'));
    http.expectOne('/api/groups/7/matches').flush([]);
  });

  it('login ignores a return address that leaves the app', async () => {
    const component = await harness.navigateByUrl('/login?returnUrl=https%3A%2F%2Fevil.example');
    fillAndSubmit(component, { username: 'Max', password: '1234' });
    http.expectOne('/api/auth/login').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/groups').flush([kumpels]);

    await vi.waitFor(() => expect(url()).toBe('/g/7'));
    flushGroupHome(7);
  });

  it('login shows the reason for a failed attempt', async () => {
    const component = await harness.navigateByUrl('/login');
    fillAndSubmit(component, { username: 'Max', password: 'falsch' });
    http
      .expectOne('/api/auth/login')
      .flush(
        { status: 401, title: 'Unauthorized', detail: 'Benutzername oder Passwort falsch' },
        { status: 401, statusText: 'Unauthorized' },
      );
    await settle();

    expect(text()).toContain('Benutzername oder Passwort falsch');
    expect(TestBed.inject(AuthApi).currentUser()).toBeNull();
  });

  it('registration signs in and leads a new user to the group list', async () => {
    const component = await harness.navigateByUrl('/register');
    fillAndSubmit(component, { username: 'Max', password: 'test1234' });

    http.expectOne('/api/auth/register').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/auth/login').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/groups').flush([]);

    await vi.waitFor(() => expect(url()).toBe('/groups'));
    http.expectOne('/api/groups').flush([]);
  });

  it('registration through a link continues where the link pointed', async () => {
    const component = await harness.navigateByUrl('/register?returnUrl=%2Fg%2F7');
    fillAndSubmit(component, { username: 'Max', password: 'test1234' });

    http.expectOne('/api/auth/register').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/auth/login').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/groups').flush([kumpels]);

    await vi.waitFor(() => expect(url()).toBe('/g/7'));
    flushGroupHome(7);
  });

  it('registration shows the reason when the name is taken', async () => {
    const component = await harness.navigateByUrl('/register');
    fillAndSubmit(component, { username: 'Max', password: 'test1234' });
    http
      .expectOne('/api/auth/register')
      .flush(
        {
          status: 409,
          title: 'Conflict',
          detail: "Ein Benutzer mit dem Namen 'Max' existiert bereits.",
        },
        { status: 409, statusText: 'Conflict' },
      );
    await settle();

    expect(text()).toContain('existiert bereits');
    http.expectNone('/api/auth/login');
  });

  it('registration needs a password of at least eight characters', async () => {
    const component = (await harness.navigateByUrl('/register')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    component.form.patchValue({ username: 'Max', password: '1234567' });
    component.submit();

    http.expectNone('/api/auth/register');
  });

  it('registration explains why a short password is not accepted', async () => {
    const component = (await harness.navigateByUrl('/register')) as unknown as { form: FormGroup };
    const text = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

    // Solange nichts getippt wurde, steht kein Fehler da
    expect(text()).not.toContain('mindestens 8 Zeichen lang sein');

    component.form.controls['password'].setValue('1234567');
    component.form.controls['password'].markAsDirty();
    harness.detectChanges();

    expect(text()).toContain('Das Passwort muss mindestens 8 Zeichen lang sein.');
    expect(
      (harness.routeNativeElement as HTMLElement).querySelector<HTMLButtonElement>(
        'button[type="submit"]',
      )!.disabled,
    ).toBe(true);

    component.form.controls['password'].setValue('12345678');
    harness.detectChanges();

    expect(text()).not.toContain('mindestens 8 Zeichen lang sein');
  });

  it('registration explains a password that is too long', async () => {
    const component = (await harness.navigateByUrl('/register')) as unknown as { form: FormGroup };
    component.form.controls['password'].setValue('a'.repeat(73));
    component.form.controls['password'].markAsDirty();
    harness.detectChanges();
    await settle();

    expect((harness.routeNativeElement as HTMLElement).textContent).toContain(
      'höchstens 72 Zeichen',
    );
  });

  it('registration accepts a password of exactly eight characters', async () => {
    const component = (await harness.navigateByUrl('/register')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    component.form.patchValue({ username: 'Max', password: '12345678' });
    component.submit();

    http.expectOne('/api/auth/register').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/auth/login').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/groups').flush([]);
    await vi.waitFor(() => expect(url()).toBe('/groups'));
    http.expectOne('/api/groups').flush([]);
  });

  it('registration refuses a password the backend cannot hash', async () => {
    const component = (await harness.navigateByUrl('/register')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    component.form.patchValue({ username: 'Max', password: 'a'.repeat(73) });
    component.submit();

    http.expectNone('/api/auth/register');
  });

  it('registration shows the password rule of the backend', async () => {
    const component = (await harness.navigateByUrl('/register')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    component.form.patchValue({ username: 'Max', password: 'abcdefgh' });
    component.submit();
    http
      .expectOne('/api/auth/register')
      .flush(
        {
          status: 409,
          title: 'Conflict',
          detail: 'Das Passwort muss mindestens 8 Zeichen lang sein.',
        },
        { status: 409, statusText: 'Conflict' },
      );
    await settle();

    expect(text()).toContain('mindestens 8 Zeichen');
  });

  it('login shows the message when too many attempts were made', async () => {
    const component = await harness.navigateByUrl('/login');
    fillAndSubmit(component, { username: 'Max', password: 'falsch123' });
    http
      .expectOne('/api/auth/login')
      .flush(
        {
          status: 429,
          title: 'Too Many Requests',
          detail: 'Zu viele Versuche. Bitte versuche es in 42 Sekunden erneut.',
        },
        { status: 429, statusText: 'Too Many Requests' },
      );
    await settle();

    expect(text()).toContain('Zu viele Versuche. Bitte versuche es in 42 Sekunden erneut.');
    expect(
      (harness.routeNativeElement as HTMLElement).querySelector<HTMLButtonElement>(
        'button[type="submit"]',
      )!.disabled,
    ).toBe(false);
  });

  // --- Profil ---

  const openProfile = async () => {
    signIn();
    await harness.navigateByUrl('/profile');
    // Die Statistiken werden beim Öffnen neu geladen
    http.expectOne('/api/auth/me').flush({ id: 1, username: 'Max' });
    http.expectOne('/api/groups').flush([kumpels]);
    await settle();
  };

  it('profile shows the account and the stats per group', async () => {
    await openProfile();

    expect(text()).toContain('Max');
    expect(text()).toContain('Kumpels');
    expect(text()).toContain('Wins: 3');
    expect(text()).toContain('75.00%');
  });

  it('deleting the account ends locally without another logout request', async () => {
    await openProfile();
    vi.spyOn(window, 'confirm').mockReturnValue(true);

    (harness.routeNativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('.btn-danger')!
      .click();
    // Das Backend beendet die Session beim Löschen selbst; ein POST /api/auth/logout hätte kein CSRF-Token mehr
    http
      .expectOne({ method: 'DELETE', url: '/api/auth/me' })
      .flush(null, { status: 204, statusText: 'No Content' });
    await settle();

    expect(TestBed.inject(AuthApi).currentUser()).toBeNull();
    await vi.waitFor(() => expect(url()).toBe('/'));
    http.expectNone('/api/auth/logout');
  });

  it('a refused account deletion keeps the user signed in and shows the reason', async () => {
    await openProfile();
    vi.spyOn(window, 'confirm').mockReturnValue(true);

    (harness.routeNativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('.btn-danger')!
      .click();
    http
      .expectOne({ method: 'DELETE', url: '/api/auth/me' })
      .flush(
        {
          status: 409,
          title: 'Conflict',
          detail: "In der Gruppe 'Kumpels' bist du der letzte Admin.",
        },
        { status: 409, statusText: 'Conflict' },
      );
    await settle();

    expect(TestBed.inject(AuthApi).currentUser()?.username).toBe('Max');
    expect(url()).toBe('/profile');
    expect(text()).toContain('der letzte Admin');
  });

  it('cancelling the confirmation deletes nothing', async () => {
    await openProfile();
    vi.spyOn(window, 'confirm').mockReturnValue(false);

    (harness.routeNativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('.btn-danger')!
      .click();

    http.expectNone('/api/auth/me');
    expect(TestBed.inject(AuthApi).currentUser()?.username).toBe('Max');
  });

  it('logout leads back to the start page', async () => {
    await openProfile();

    (harness.routeNativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('.btn-primary')!
      .click();
    http.expectOne({ method: 'POST', url: '/api/auth/logout' }).flush(null);
    await settle();

    expect(TestBed.inject(AuthApi).currentUser()).toBeNull();
    await vi.waitFor(() => expect(url()).toBe('/'));
  });
});
