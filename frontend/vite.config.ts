import adapter from '@sveltejs/adapter-node';
import { svelteDevtools } from '@sveltejs/vite-devtools-svelte';
import { sveltekit } from '@sveltejs/kit/vite';
import tailwindcss from '@tailwindcss/vite';
import { defineConfig } from 'vite';

export default defineConfig({
	server: {
		port: 5173,
		strictPort: true,
		proxy: {
			'/api': {
				target: 'http://localhost:8080',
				changeOrigin: true
			}
		}
	},
	plugins: [
		svelteDevtools(),
		tailwindcss(),
		sveltekit({
			adapter: adapter(),
			alias: { '$lib': 'src/lib' },
			compilerOptions: {
				runes: ({ filename }) =>
					filename.split(/[/\\]/).includes('node_modules') ? undefined : true
			}
		})
	],
	devtools: { apply: 'serve', clientAuth: true }
});
