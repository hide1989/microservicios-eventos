up:
	docker compose up --build -d

down:
	docker compose down

logs:
	docker compose logs -f

watch-events:
	docker compose logs -f enrollment-service | grep --line-buffered "EVENTO PUBLICADO"
