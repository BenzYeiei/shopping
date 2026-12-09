import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { SupplierService } from '../supplier.service';

@Component({
  selector: 'app-supplier-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './supplier-form.html',
})
export class SupplierFormComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private fb = inject(FormBuilder);
  private supplierService = inject(SupplierService);

  editId = signal<number | null>(null);
  loading = signal(false);
  error = signal('');

  form = this.fb.group({
    code:         ['', Validators.required],
    name:         ['', Validators.required],
    contact:      [''],
    address:      [''],
    taxId:        [''],
    paymentTerms: [''],
  });

  get isEdit() { return this.editId() !== null; }

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.editId.set(+id);
      this.supplierService.getOne(+id).subscribe({
        next: (s) => this.form.patchValue({
          code: s.code, name: s.name, contact: s.contact ?? '',
          address: s.address ?? '', taxId: s.taxId ?? '', paymentTerms: s.paymentTerms ?? '',
        }),
        error: () => this.error.set('โหลดข้อมูลไม่สำเร็จ'),
      });
    }
  }

  submit() {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.loading.set(true);
    const v = this.form.value;
    const req = {
      code: v.code!, name: v.name!,
      contact: v.contact || null, address: v.address || null,
      taxId: v.taxId || null, paymentTerms: v.paymentTerms || null,
    };

    const call$: Observable<unknown> = this.isEdit
      ? this.supplierService.update(this.editId()!, req)
      : this.supplierService.create(req);

    call$.subscribe({
      next: () => this.router.navigate(['/suppliers']),
      error: () => { this.error.set('บันทึกไม่สำเร็จ'); this.loading.set(false); },
    });
  }
}
