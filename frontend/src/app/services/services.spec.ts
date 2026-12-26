import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EntrepriseService } from './entreprise.service';
import { EquipeService } from './equipe.service';
import { ProjetService } from './projet.service';
import { ProjetDetailleService } from './projet-detaille.service';

describe('Services REST', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  const cas: [string, any][] = [
    ['/api/entreprise', EntrepriseService],
    ['/api/equipe', EquipeService],
    ['/api/projet', ProjetService],
    ['/api/projet-detaille', ProjetDetailleService],
  ];

  for (const [api, type] of cas) {
    it(`${api} : appelle les bonnes URL`, () => {
      const service = TestBed.inject<any>(type);
      service.getAll().subscribe();
      expect(http.expectOne(`${api}/all`).request.method).toBe('GET');
      service.getById(1).subscribe();
      expect(http.expectOne(`${api}/get/1`).request.method).toBe('GET');
      service.add({}).subscribe();
      expect(http.expectOne(`${api}/add`).request.method).toBe('POST');
      service.update({ id: 1 }).subscribe();
      expect(http.expectOne(`${api}/update`).request.method).toBe('PUT');
      service.delete(1).subscribe();
      expect(http.expectOne(`${api}/delete/1`).request.method).toBe('DELETE');
    });
  }

  it('affecte une équipe à une entreprise et un détail à un projet', () => {
    TestBed.inject(EquipeService).assignToEntreprise(1, 2).subscribe();
    expect(http.expectOne('/api/equipe/assign-entreprise/1/2').request.method).toBe('PUT');
    TestBed.inject(ProjetDetailleService).assignToProjet(3, 4).subscribe();
    expect(http.expectOne('/api/projet-detaille/assign-projet/3/4').request.method).toBe('PUT');
  });
});
