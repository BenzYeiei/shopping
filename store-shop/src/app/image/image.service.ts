import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface ImageResponse {
  id: number;
  filename: string;
  contentType: string;
  width: number;
  height: number;
  url: string;
}

@Injectable({ providedIn: 'root' })
export class ImageService {
  private http = inject(HttpClient);

  upload(file: File): Observable<ImageResponse> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<ImageResponse>('/v1/images', form);
  }
}
