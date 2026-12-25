FROM node:22-alpine AS build
WORKDIR /app
ARG VITE_API_BASE_URL=http://localhost:8080
ARG VITE_OIDC_AUTHORITY=http://localhost:8180
ARG VITE_OIDC_REALM=neighbourlink
ARG VITE_OIDC_CLIENT_ID=neighbourlink-api
ARG VITE_OIDC_REDIRECT_URI=http://localhost:5173/
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL \
    VITE_OIDC_AUTHORITY=$VITE_OIDC_AUTHORITY \
    VITE_OIDC_REALM=$VITE_OIDC_REALM \
    VITE_OIDC_CLIENT_ID=$VITE_OIDC_CLIENT_ID \
    VITE_OIDC_REDIRECT_URI=$VITE_OIDC_REDIRECT_URI
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
