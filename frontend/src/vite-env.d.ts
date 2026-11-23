/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Endereco da API. Ver BASE_URL em src/api/http.ts. */
  readonly VITE_API_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
