require('esbuild').buildSync({
  entryPoints: ['src/App.jsx'],
  bundle: true,
  minify: true,
  loader: { '.woff2': 'dataurl', '.woff': 'dataurl' },
  outfile: 'app.js',
})
