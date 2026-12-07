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
  kumpels,
  uni,
} from '../../testing/page-harness';

describe('group list', () => {
  setupPageTests();

  it('the group list shows role, members and stats', async () => {
    signIn([kumpels, uni]);
    await harness.navigateByUrl('/groups');
    http.expectOne('/api/groups').flush([kumpels, uni]);
    await settle();

    expect(text()).toContain('Kumpels');
    expect(text()).toContain('3 Mitglieder');
    expect(text()).toContain('75.00%');
    expect(text().match(/Admin/g)?.length).toBe(1);
  });

  it('creating a group opens it', async () => {
    signIn([]);
    const component = (await harness.navigateByUrl('/groups')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    http.expectOne('/api/groups').flush([]);

    component.form.patchValue({ name: ' Kumpels ', displayName: '  ' });
    component.submit();
    const req = http.expectOne({ method: 'POST', url: '/api/groups' });
    expect(req.request.body).toEqual({ name: 'Kumpels', displayName: undefined });
    req.flush(kumpels);

    await vi.waitFor(() => expect(url()).toBe('/g/7'));
    flushGroupHome(7);
  });

  it('creating a group shows the reason when it is refused', async () => {
    signIn([]);
    const component = (await harness.navigateByUrl('/groups')) as unknown as {
      form: FormGroup;
      submit(): void;
    };
    http.expectOne('/api/groups').flush([]);

    component.form.patchValue({ name: 'Eins zu viel' });
    component.submit();
    http
      .expectOne({ method: 'POST', url: '/api/groups' })
      .flush(
        {
          status: 409,
          title: 'Conflict',
          detail: 'Du kannst höchstens in 20 Gruppen Mitglied sein.',
        },
        { status: 409, statusText: 'Conflict' },
      );
    await settle();

    expect(text()).toContain('höchstens in 20 Gruppen');
    expect(url()).toBe('/groups');
  });
});
