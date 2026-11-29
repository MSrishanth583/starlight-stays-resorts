FROM mysql:8.4
COPY database/init.sql /docker-entrypoint-initdb.d/01-starlight-schemas.sql
CMD ["--innodb-buffer-pool-size=128M", "--max-connections=50"]
