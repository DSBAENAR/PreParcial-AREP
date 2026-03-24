# Cheatsheet - Docker, TLS/HTTPS y EC2

## Docker

### Comandos esenciales
```bash
# Construir imagen
docker build -t mi-app .

# Ejecutar contenedor
docker run -d -p 8080:8080 --name mi-app mi-app
docker run -d -p 8080:8080 -e MI_VAR=valor --name mi-app mi-app

# Contenedores
docker ps                          # corriendo
docker ps -a                       # todos
docker stop <nombre>
docker start <nombre>
docker rm <nombre>
docker logs -f <nombre>
docker exec -it <nombre> /bin/bash

# Imágenes
docker images
docker rmi <imagen>

# Limpieza
docker system prune
```

### Dockerfile (multi-stage Spring Boot)
```dockerfile
# Stage 1: Compilar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:resolve
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Ejecutar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Docker Compose
```yaml
services:
  proxy:
    build: .
    ports:
      - 8080:8080
    environment:
      - MAIN_SERVER_PORT=http://math1:8081
      - PASSIVE_SERVER_PORT=http://math2:8081
    depends_on:
      - math1
      - math2

  math1:
    build: .
    ports:
      - 8081:8081
    command: ["java", "-jar", "app.jar", "--server.port=8081"]

  math2:
    build: .
    ports:
      - 8082:8082
    command: ["java", "-jar", "app.jar", "--server.port=8082"]
```

```bash
docker-compose up --build -d       # construir y levantar
docker-compose down                # tumbar todo
docker-compose logs -f proxy       # ver logs
docker-compose ps                  # ver estado
docker-compose stop math1          # tumbar un servicio
docker-compose start math1         # levantar un servicio
```

---

## TLS/HTTPS Certificates

### Opción 1: keytool (Java/Spring Boot directo)

```bash
# Generar KeyStore con certificado autofirmado
keytool -genkeypair -alias ecikeypair -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore ecikeystore.p12 -validity 3650

# Exportar certificado
keytool -export -keystore ecikeystore.p12 -alias ecikeypair -file ecicert.cer

# Importar certificado a TrustStore
keytool -import -file ecicert.cer -alias firstCA -keystore myTrustStore
```

application.properties:
```properties
server.port=8443
server.ssl.key-store-type=PKCS12
server.ssl.key-store=classpath:keystore/ecikeystore.p12
server.ssl.key-store-password=tu_password
server.ssl.key-alias=ecikeypair
server.ssl.enabled=true
```

### Comunicacion segura entre 2 servidores

```bash
# Servidor 1: generar llaves
keytool -genkeypair -alias server1 -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore keystore1.p12 -validity 3650

# Servidor 1: exportar certificado
keytool -export -keystore keystore1.p12 -alias server1 -file server1.cer

# Servidor 2: importar cert de Servidor 1 en su TrustStore
keytool -import -file server1.cer -alias server1CA -keystore truststore2

# Repetir al reves para Servidor 2 -> Servidor 1
```

### Opcion 2: openssl (para Apache)

```bash
sudo openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
  -keyout /etc/pki/tls/private/server.key \
  -out /etc/pki/tls/certs/server.crt
```

---

## EC2 / SSH / Despliegue

### Conexion SSH
```bash
chmod 400 mi-llave.pem
ssh -i "mi-llave.pem" ec2-user@<IP-PUBLICA>
```

### Subir archivos con SCP
```bash
# Subir JAR
scp -i "mi-llave.pem" target/app.jar ec2-user@<IP>:/home/ec2-user/

# Subir directorio completo
scp -i "mi-llave.pem" -r ./mi-proyecto ec2-user@<IP>:/home/ec2-user/
```

### Instalar Java 17 (Amazon Linux)
```bash
sudo yum install -y java-17-amazon-corretto-devel
java -version
```

### Instalar Maven y Git
```bash
sudo yum install -y maven git
```

### Instalar Docker
```bash
sudo yum install -y docker
sudo systemctl start docker
sudo systemctl enable docker
sudo usermod -aG docker ec2-user
# Re-login para aplicar grupo
```

### Ejecutar app
```bash
# Clonar y compilar
git clone https://github.com/tu-repo.git
cd tu-repo
mvn clean package -DskipTests

# Math Service
java -jar target/app.jar --server.port=8081

# Proxy con variables de entorno
MAIN_SERVER_PORT=http://<IP-MATH1>:8081 \
PASSIVE_SERVER_PORT=http://<IP-MATH2>:8081 \
java -jar target/app.jar --server.port=8080

# Ejecutar en background (sobrevive al cerrar SSH)
nohup java -jar app.jar --server.port=8081 &

# Ver procesos Java
ps aux | grep java

# Matar proceso
kill <PID>
```

### Variables de entorno
```bash
# Solo para un comando
MI_VAR=valor java -jar app.jar

# Para la sesion
export MI_VAR=valor
java -jar app.jar

# Persistente
echo 'export MI_VAR=valor' >> ~/.bashrc
source ~/.bashrc
```

### Apache como Reverse Proxy (HTTPS)
```bash
# Instalar
sudo yum install -y httpd mod_ssl

# Generar certificados
sudo openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
  -keyout /etc/pki/tls/private/server.key \
  -out /etc/pki/tls/certs/server.crt

# Configurar proxy: /etc/httpd/conf.d/proxy-ssl.conf
<VirtualHost *:443>
    SSLEngine on
    SSLCertificateFile /etc/pki/tls/certs/server.crt
    SSLCertificateKeyFile /etc/pki/tls/private/server.key
    ProxyPreserveHost On
    ProxyPass / http://localhost:8080/
    ProxyPassReverse / http://localhost:8080/
</VirtualHost>

# Iniciar
sudo systemctl start httpd
sudo systemctl enable httpd
```

### Security Groups (puertos a abrir)
| Servicio | Puerto | Desde |
|----------|--------|-------|
| SSH | 22 | Tu IP |
| HTTP | 80 | 0.0.0.0/0 |
| HTTPS | 443 | 0.0.0.0/0 |
| Spring Boot | 8080/8081 | IP privada del proxy o 0.0.0.0/0 |

### Comandos Linux utiles
```bash
ss -tlnp                  # ver puertos en uso
curl http://localhost:8080 # probar endpoint
tail -f nohup.out         # ver logs en background
lsof -i :8080             # que proceso usa el puerto
kill $(lsof -ti :8080)    # matar proceso en ese puerto
```
