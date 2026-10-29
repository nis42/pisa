// SQLite WASM with OPFS requires cross-origin isolation (SharedArrayBuffer).
// Production hosting must send the same headers.
;(function(config) {
  if (config.devServer) {
    config.devServer.headers = [
      { key: 'Cross-Origin-Opener-Policy', value: 'same-origin' },
      { key: 'Cross-Origin-Embedder-Policy', value: 'require-corp' }
    ]
  }
})(config);
