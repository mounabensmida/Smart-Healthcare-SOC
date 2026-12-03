# Image d'exécution : nginx + le client Web compilé.
# L'application est compilée avant sur le PC (comme les jar des services) :
#   cd client-web ; npm install ; npm run build
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY dist/client-web/browser /usr/share/nginx/html
EXPOSE 80
