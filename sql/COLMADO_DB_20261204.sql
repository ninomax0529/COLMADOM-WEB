-- MySQL dump 10.13  Distrib 8.4.4, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: db_colmadom
-- ------------------------------------------------------
-- Server version	8.4.4

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `db_colmadom`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `db_colmadom` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `db_colmadom`;

--
-- Table structure for table `ajuste_inventario`
--

DROP TABLE IF EXISTS `ajuste_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ajuste_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date NOT NULL,
  `fecha_registro` datetime NOT NULL,
  `usuario` int NOT NULL,
  `tipo_ajuste` int NOT NULL,
  `observacion` text NOT NULL,
  `anulado` tinyint(1) NOT NULL,
  `nombre_usuario` varchar(80) DEFAULT NULL,
  `fecha_anulado` date DEFAULT NULL,
  `almacen` int DEFAULT NULL,
  `nombre_almacen` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_ajuste_inv_usuario` (`usuario`),
  KEY `fk_ajuste_inv_tipo` (`tipo_ajuste`),
  KEY `fk_ajuste_inv_alm_idx` (`almacen`),
  CONSTRAINT `fk_ajuste_inv_alm` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_ajuste_inv_tipo` FOREIGN KEY (`tipo_ajuste`) REFERENCES `tipo_ajuste` (`codigo`),
  CONSTRAINT `fk_ajuste_inv_usuario` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ajuste_inventario`
--

LOCK TABLES `ajuste_inventario` WRITE;
/*!40000 ALTER TABLE `ajuste_inventario` DISABLE KEYS */;
INSERT INTO `ajuste_inventario` VALUES (1,'2026-11-17','2026-11-17 10:13:53',1,1,'aumento',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(18,'2026-11-19','2026-11-19 17:00:15',1,1,'aumento',0,'ADMIN',NULL,2,'DISPONIBLE PARA LA VENTA'),(19,'2026-11-20','2026-11-20 08:14:16',1,1,'aumento',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(20,'2026-11-25','2026-11-25 11:40:54',1,1,'Conteo cÃ­clico #1 (sobrante)',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(21,'2026-11-25','2026-11-25 11:40:55',1,2,'Conteo cÃ­clico #1 (faltante)',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(22,'2026-11-27','2026-11-27 15:51:28',1,2,'reducion',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(23,'2026-11-27','2026-11-27 15:53:18',1,2,'aumento',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(24,'2026-11-27','2026-11-27 15:59:42',1,1,'aumento de 2',0,'ADMIN',NULL,1,'ALMCEN  PRINCIPAL'),(25,'2026-12-04','2026-12-04 09:00:25',1,1,'aumento',0,'admin',NULL,1,'ALMCEN  PRINCIPAL');
/*!40000 ALTER TABLE `ajuste_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `almacen`
--

DROP TABLE IF EXISTS `almacen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `almacen` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(50) DEFAULT NULL,
  `ubicacion` varchar(120) DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL,
  `creado_por` varchar(50) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `almacen`
--

LOCK TABLES `almacen` WRITE;
/*!40000 ALTER TABLE `almacen` DISABLE KEYS */;
INSERT INTO `almacen` VALUES (1,'ALMCEN  PRINCIPAL','LOCAL','2026-09-15 04:00:00','ADMIN'),(2,'DISPONIBLE PARA LA VENTA','LOCAL','2026-09-25 04:00:00','ADMIN');
/*!40000 ALTER TABLE `almacen` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `aplicacion_credito_proveedor`
--

DROP TABLE IF EXISTS `aplicacion_credito_proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `aplicacion_credito_proveedor` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `devolucion` int NOT NULL,
  `factura_compra` int NOT NULL,
  `recibo_egreso` int NOT NULL,
  `monto` decimal(14,2) NOT NULL,
  `fecha` datetime NOT NULL,
  `usuario` varchar(60) DEFAULT NULL,
  `anulada` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`codigo`),
  KEY `idx_aplcred_devolucion` (`devolucion`),
  KEY `fk_aplcred_factura` (`factura_compra`),
  KEY `fk_aplcred_recibo` (`recibo_egreso`),
  CONSTRAINT `fk_aplcred_devolucion` FOREIGN KEY (`devolucion`) REFERENCES `devolucion_proveedor` (`codigo`),
  CONSTRAINT `fk_aplcred_factura` FOREIGN KEY (`factura_compra`) REFERENCES `factura_de_compra` (`codigo`),
  CONSTRAINT `fk_aplcred_recibo` FOREIGN KEY (`recibo_egreso`) REFERENCES `recibo_de_egreso` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `aplicacion_credito_proveedor`
--

LOCK TABLES `aplicacion_credito_proveedor` WRITE;
/*!40000 ALTER TABLE `aplicacion_credito_proveedor` DISABLE KEYS */;
/*!40000 ALTER TABLE `aplicacion_credito_proveedor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `articulo`
--

DROP TABLE IF EXISTS `articulo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `articulo` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `numero` int NOT NULL,
  `descripcion` text,
  `codigo_de_barra` varchar(80) DEFAULT NULL,
  `categoria` int DEFAULT NULL,
  `sub_categoria` int DEFAULT NULL,
  `existencia` decimal(12,2) DEFAULT NULL,
  `maximo` decimal(12,2) DEFAULT NULL,
  `minimo` decimal(12,2) DEFAULT NULL,
  `precio_compra` decimal(12,2) DEFAULT NULL,
  `precio_venta` decimal(12,2) DEFAULT NULL,
  `precio_venta_con_itbis` decimal(12,2) DEFAULT NULL,
  `precio_venta_anterior` decimal(12,2) DEFAULT NULL,
  `exento_itbis` bit(1) NOT NULL DEFAULT b'0',
  `inventariable` bit(1) NOT NULL,
  `permitir_venta_sin_existencia` bit(1) NOT NULL DEFAULT b'0',
  `tipo_articulo` int DEFAULT NULL,
  `margen_beneficio` decimal(12,4) DEFAULT NULL,
  `porciento_utilidad` decimal(9,4) DEFAULT NULL,
  `modelo` varchar(25) DEFAULT NULL,
  `marca` varchar(80) DEFAULT NULL,
  `linea_articulo` int DEFAULT NULL,
  `nombre_linea` varchar(80) DEFAULT NULL,
  `para_venta` bit(1) NOT NULL DEFAULT b'1',
  `para_consumo` bit(1) NOT NULL,
  `ruta_img` varchar(80) DEFAULT NULL,
  `compuesto` bit(1) NOT NULL DEFAULT b'0',
  `secuencia_documento` int DEFAULT NULL,
  `itbis_gravado` decimal(5,2) DEFAULT NULL,
  `venta_agranel` bit(1) NOT NULL DEFAULT b'0',
  `unidad_de_venta` int DEFAULT NULL,
  `creado_por` varchar(50) DEFAULT NULL,
  `fecha_creacion` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_actualizacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `perecedero` bit(1) NOT NULL DEFAULT b'0',
  `controla_lote` bit(1) NOT NULL DEFAULT b'0',
  `fecha_vencimiento` date DEFAULT NULL,
  `habilitado` bit(1) NOT NULL DEFAULT b'1',
  `unidad_base` int DEFAULT NULL,
  `nombre_unidad_base` varchar(20) DEFAULT NULL,
  `metodo_de_costeo` int DEFAULT NULL,
  `dias_vencimiento` int DEFAULT NULL,
  `envase` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `categoria` (`categoria`),
  KEY `sub_categoria` (`sub_categoria`),
  KEY `tipo_articulo` (`tipo_articulo`),
  KEY `fk_articulo_secuecia_doc` (`secuencia_documento`),
  KEY `fk_articulo_unidad_de_venta` (`unidad_de_venta`),
  KEY `fk_articulo_unidad_idx` (`unidad_base`),
  KEY `fk_articulo_envase` (`envase`),
  CONSTRAINT `fk_articulo_envase` FOREIGN KEY (`envase`) REFERENCES `envase` (`codigo`),
  CONSTRAINT `fk_articulo_unidad` FOREIGN KEY (`unidad_base`) REFERENCES `unidad` (`codigo`),
  CONSTRAINT `fk_articulo_unidad_de_venta` FOREIGN KEY (`unidad_de_venta`) REFERENCES `unidad_de_venta` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=48 DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `articulo`
--

LOCK TABLES `articulo` WRITE;
/*!40000 ALTER TABLE `articulo` DISABLE KEYS */;
INSERT INTO `articulo` VALUES (1,0,'SALSA LINDA DE 1 KG','',NULL,NULL,0.00,NULL,NULL,50.00,60.00,NULL,NULL,_binary '\0',_binary '\0',_binary '',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-23 16:19:09','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,NULL),(2,0,'LECHE RICA LISTA MIL','',4,NULL,2.00,14.00,8.00,75.95,90.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-20 00:00:00','2026-12-04 20:29:36',_binary '',_binary '','2026-12-04',_binary '',1,'UNIDAD',2,15,NULL),(3,0,'SOPITA DOÃ‘A GALLINA',NULL,NULL,NULL,0.00,NULL,NULL,10.00,15.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',6,'SOBRE',NULL,NULL,NULL),(4,0,'SAZON RANCHERO','',NULL,NULL,0.00,NULL,NULL,10.00,15.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '\0',_binary '',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(5,0,'LECHE NIDO','',4,NULL,0.00,NULL,NULL,35.00,45.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '',_binary '','2026-12-04',_binary '',1,'UNIDAD',2,15,NULL),(6,0,'ARROZ PINCO DE 1LB',NULL,NULL,NULL,0.00,NULL,NULL,25.00,30.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(7,0,'PLATANO VERDE','',NULL,NULL,0.00,NULL,NULL,12.00,20.00,NULL,NULL,_binary '\0',_binary '\0',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(8,0,'QUESO CHEDA LB',NULL,NULL,NULL,0.00,NULL,NULL,150.00,180.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',2,NULL,'2026-11-23 16:19:09','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',NULL,NULL,NULL,NULL,NULL),(9,0,'CERVESA PRESIDENTE PQ','',NULL,NULL,262.00,95.00,56.00,55.00,75.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-10-08 12:18:17','2026-12-04 20:29:36',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,1),(12,0,'BERENJENA MORADA','',NULL,NULL,0.00,NULL,NULL,12.00,15000.00,NULL,NULL,_binary '\0',_binary '\0',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(27,0,'FOSFORO','',12,NULL,264.00,42.00,25.00,10.00,15.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-10-08 12:18:17','2026-12-04 20:29:36',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,NULL),(28,0,'AVNA FRESCA',NULL,NULL,NULL,0.00,NULL,NULL,40.00,50.00,NULL,NULL,_binary '\0',_binary '\0',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-10-08 12:18:17','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',NULL,NULL,NULL,NULL,NULL),(31,0,'QUESO GEO','',NULL,NULL,0.00,NULL,NULL,10.00,15.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',2,NULL,'2026-10-08 12:18:17','2026-11-25 16:47:25',_binary '',_binary '','2026-12-03',_binary '',4,'LIBRA',2,10,NULL),(32,0,'SALAMI ESTELAR',NULL,NULL,NULL,0.00,NULL,NULL,40.00,50.00,NULL,NULL,_binary '\0',_binary '\0',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-06 16:32:41','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(33,0,'ACEITE CRISOL','',NULL,NULL,0.00,NULL,NULL,60.00,80.00,NULL,NULL,_binary '\0',_binary '\0',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-23 16:19:09','2026-12-01 17:51:13',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,NULL),(34,0,'ARROZ LA GARZA DE 1LBS',NULL,NULL,NULL,0.00,NULL,NULL,25.00,30.00,NULL,NULL,_binary '\0',_binary '\0',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,NULL,_binary '\0',1,NULL,'2026-11-23 16:19:09','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(35,0,'MALAGUETA DE LA INDIA','',NULL,NULL,0.00,NULL,NULL,NULL,NULL,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,NULL,_binary '\0',1,NULL,'2026-11-23 16:19:09','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(36,0,'GUINEO VERDE','',NULL,NULL,0.00,NULL,NULL,5.00,8.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,NULL,_binary '\0',1,NULL,'2026-11-17 10:04:12','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(37,0,'CAFE SANTO DOMINGO DE 1/2 LB','',NULL,NULL,10.00,8.00,5.00,200.00,250.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,NULL,_binary '\0',1,NULL,'2026-11-17 00:00:00','2026-12-04 20:29:36',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',NULL,NULL,NULL),(38,0,'MANZANA ROJA','',6,NULL,66.00,27.00,16.00,50.00,70.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',1,NULL,'2026-11-17 00:00:00','2026-12-04 20:29:36',_binary '',_binary '','2026-12-09',_binary '',1,'UNIDAD',2,14,NULL),(39,0,'TOMATE BACELO','',6,NULL,1.00,43.00,25.00,25.00,35.00,NULL,NULL,_binary '',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',2,NULL,'2026-11-17 00:00:00','2026-12-04 20:29:36',_binary '',_binary '','2026-11-26',_binary '',4,'LIBRA',2,6,NULL),(40,0,'YUCA ROJA','',12,NULL,44.00,11.00,5.00,25.00,35.00,NULL,NULL,_binary '',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '\0',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',2,NULL,'2026-11-23 00:00:00','2026-12-04 20:29:36',_binary '',_binary '','2026-11-30',_binary '',4,'LIBRA',2,5,NULL),(41,0,'PAPA BLANCA','',NULL,NULL,0.00,NULL,NULL,50.00,60.00,NULL,NULL,_binary '\0',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,18.00,_binary '\0',2,NULL,'2026-11-24 15:24:04','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',4,'LIBRA',2,NULL,NULL),(42,0,'AJI MORRON VERDE','',NULL,NULL,0.00,NULL,NULL,15.00,20.00,NULL,NULL,_binary '',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',2,NULL,'2026-11-24 15:30:25','2026-11-25 16:47:25',_binary '\0',_binary '\0',NULL,_binary '',4,'LIBRA',2,NULL,NULL),(43,0,'HUEVO BLANCO','',NULL,NULL,0.00,NULL,NULL,8.00,10.00,NULL,NULL,_binary '',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',1,NULL,'2026-11-30 11:48:50','2026-11-30 15:48:50',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,NULL),(44,0,'PAN DE TRIGO','',7,NULL,0.00,NULL,NULL,100.00,130.00,NULL,NULL,_binary '',_binary '',_binary '\0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',1,NULL,'2026-12-01 13:54:41','2026-12-01 17:55:19',_binary '',_binary '','2026-12-11',_binary '',1,'UNIDAD',2,10,NULL),(45,0,'DEPÃ“SITO CASCO DE CERVEZA','',NULL,NULL,0.00,19.00,9.00,0.00,300.00,NULL,NULL,_binary '',_binary '\0',_binary '',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '\0',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',1,'sistema','2026-12-01 16:44:46','2026-12-04 20:29:36',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,NULL),(46,0,'DEPÃ“SITO GARRAFÃ“N DE AGUA','',NULL,NULL,0.00,NULL,NULL,0.00,150.00,NULL,NULL,_binary '',_binary '\0',_binary '',NULL,NULL,NULL,NULL,NULL,NULL,NULL,_binary '\0',_binary '\0',NULL,_binary '\0',NULL,0.00,_binary '\0',1,'sistema','2026-12-01 16:44:46','2026-12-01 20:44:46',_binary '\0',_binary '\0',NULL,_binary '',1,'UNIDAD',2,NULL,NULL);
/*!40000 ALTER TABLE `articulo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `articulo_almacen`
--

DROP TABLE IF EXISTS `articulo_almacen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `articulo_almacen` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(100) DEFAULT NULL,
  `almacen` int NOT NULL,
  `nombre_almacen` varchar(50) DEFAULT NULL,
  `existencia` decimal(12,2) NOT NULL,
  `minimo` decimal(12,2) NOT NULL,
  `maximo` decimal(12,2) NOT NULL,
  `unidad` int DEFAULT NULL,
  `nombre_unidad` varchar(20) DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `fecha_actualizacion` timestamp NULL DEFAULT NULL,
  `creado_por` varchar(50) DEFAULT NULL,
  `actualizado_por` varchar(50) DEFAULT NULL,
  `ubicacion_pasillo` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_existencia_articulo` (`articulo`) USING BTREE,
  KEY `fk_existencia_almacen` (`almacen`) USING BTREE,
  KEY `fk_existencia_art_unidad` (`unidad`),
  CONSTRAINT `articulo_almacen_art` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `articulo_almacen_ibfk_1` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `articulo_almacen_ibfk_4` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=67 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `articulo_almacen`
--

LOCK TABLES `articulo_almacen` WRITE;
/*!40000 ALTER TABLE `articulo_almacen` DISABLE KEYS */;
INSERT INTO `articulo_almacen` VALUES (1,3,'SOPITA DOÃ‘A GALLINA',1,'ALMCEN  PRINCIPAL',0.00,5.00,999999.00,6,'SOBRE','2026-11-17 14:04:12','2026-10-15 18:57:53','admin',NULL,'A012'),(2,3,'SOPITA DOÃ‘A GALLINA',2,'DISPONIBLE PARA LA VENTA',0.00,5.00,5.00,6,'SOBRE','2026-10-15 18:57:53','2026-10-15 18:57:53','admin',NULL,'A012'),(11,27,'FOSFORO',1,'ALMCEN  PRINCIPAL',241.00,10.00,999999.00,1,'UNIDAD','2026-11-23 20:50:45','2026-11-23 20:50:45','admin',NULL,'A012'),(12,28,'AVNA FRESCA',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-10-06 17:31:10','2026-10-06 17:31:10','admin',NULL,'A013'),(13,31,'QUESO GEO',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,4,'LIBRA','2026-11-23 20:41:30','2026-11-23 20:41:30','admin',NULL,'A012'),(14,31,'QUESO GEO',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,4,'LIBRA','2026-11-23 20:41:30','2026-11-23 20:41:30','admin',NULL,'A012'),(15,32,'SALAMI ESTELAR',1,'ALMCEN  PRINCIPAL',0.00,5.00,10.00,1,'UNIDAD','2026-10-09 15:06:21','2026-10-09 15:06:21','admin',NULL,'A012'),(16,32,'SALAMI ESTELAR',2,'DISPONIBLE PARA LA VENTA',0.00,1.00,1.00,1,'UNIDAD','2026-10-09 15:06:21','2026-10-09 15:06:21','admin',NULL,'A012'),(17,33,'ACEITE CRISOL',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-12-01 17:53:09','2026-12-01 17:53:09','admin',NULL,'A012'),(18,33,'ACEITE CRISOL',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-12-01 17:53:09','2026-12-01 17:53:09','admin',NULL,'A012'),(19,1,'SALSA LINDA DE 1 KG',1,'ALMCEN  PRINCIPAL',0.00,10.00,999999.00,1,'UNIDAD','2026-11-24 19:27:08','2026-11-24 19:27:08','admin',NULL,'A012'),(20,1,'SALSA LINDA DE 1 KG',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-24 19:27:08','2026-11-24 19:27:08','admin',NULL,'A012'),(21,2,'LECHE RICA LISTA MIL ',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-19 21:52:29','2026-11-19 21:52:29','admin',NULL,'A012'),(22,2,'LECHE RICA LISTA MIL ',2,'DISPONIBLE PARA LA VENTA',2.00,0.00,999999.00,1,'UNIDAD','2026-11-19 21:52:29','2026-11-19 21:52:29','admin',NULL,'A012'),(23,34,'ARROZ  LA GARZA DE  1LBS',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-14 15:40:26','admin',NULL,'A012'),(24,34,'ARROZ  LA GARZA DE  1LBS',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-14 15:40:26','admin',NULL,'A012'),(25,4,'SAZON RANCHERO',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-12 18:52:39','2026-11-12 18:52:39','admin',NULL,'A012'),(26,4,'SAZON RANCHERO',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-11-12 18:52:39','admin',NULL,'A012'),(27,6,'ARROZ PINCO DE 1LB',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-16 20:45:29','admin',NULL,'A012'),(28,6,'ARROZ PINCO DE 1LB',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-10-16 20:45:29','2026-10-16 20:45:29','admin',NULL,'A012'),(29,5,'LECHE NIDO',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-19 21:52:44','2026-11-19 21:52:44','admin',NULL,'A012'),(30,5,'LECHE NIDO',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-19 21:52:44','2026-11-19 21:52:44','admin',NULL,'A012'),(33,7,'PLATANO VERDE',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-11-06 17:40:30','admin',NULL,'A012'),(34,7,'PLATANO VERDE',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-11-06 17:40:30','admin',NULL,'A012'),(35,12,'BERENJENA MORADA',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-29 20:21:58','admin',NULL,'A012'),(36,12,'BERENJENA MORADA',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-29 20:21:58','admin',NULL,'A012'),(37,35,'malagueta de la india',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-29 14:10:55','admin',NULL,'A012'),(38,35,'malagueta de la india',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-29 14:10:55','admin',NULL,'A012'),(39,36,'GUINEO VERDE',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-29 14:31:39','admin',NULL,'A012'),(40,36,'GUINEO VERDE',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-10-29 14:31:39','admin',NULL,'A012'),(41,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,'ALMCEN  PRINCIPAL',0.00,10.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-11-16 15:48:11','admin',NULL,'A012'),(42,37,'CAFE SANTO DOMINGO DE 1/2 LB',2,'DISPONIBLE PARA LA VENTA',10.00,10.00,999999.00,1,'UNIDAD','2026-11-17 14:04:12','2026-11-16 15:48:11','admin',NULL,'A012'),(43,38,'MANZANA ROJA',1,'ALMCEN  PRINCIPAL',33.00,0.00,999999.00,1,'UNIDAD','2026-11-25 19:24:08','2026-11-25 19:24:08','admin',NULL,'A012'),(44,38,'MANZANA ROJA',2,'DISPONIBLE PARA LA VENTA',33.00,0.00,999999.00,1,'UNIDAD','2026-11-25 19:24:08','2026-11-25 19:24:08','admin',NULL,'A012'),(45,39,'tomate bacelo',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,4,'LIBRA','2026-11-20 12:22:57','2026-11-20 12:22:57','admin',NULL,'A012'),(46,39,'tomate bacelo',2,'DISPONIBLE PARA LA VENTA',1.00,0.00,999999.00,4,'LIBRA','2026-11-20 12:22:57','2026-11-20 12:22:57','admin',NULL,'A012'),(47,40,'YUCA ROJA',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,4,'LIBRA','2026-11-25 19:25:22','2026-11-25 19:25:22','admin',NULL,'A012'),(48,40,'YUCA ROJA',2,'DISPONIBLE PARA LA VENTA',44.00,0.00,999999.00,4,'LIBRA','2026-11-25 19:25:22','2026-11-25 19:25:22','admin',NULL,'A012'),(49,41,'PAPA BLANCA',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,4,'LIBRA','2026-11-23 20:26:44','2026-11-23 20:26:44','admin',NULL,'A012'),(50,41,'PAPA BLANCA',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,4,'LIBRA','2026-11-23 20:26:44','2026-11-23 20:26:44','admin',NULL,'A012'),(51,27,'FOSFORO',2,'DISPONIBLE PARA LA VENTA',23.00,20.00,999999.00,1,'UNIDAD','2026-11-23 20:50:45','2026-11-23 20:50:45','admin',NULL,'A012'),(52,42,'AJI MORRON VERDE',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,4,'LIBRA','2026-11-24 19:30:25','2026-11-24 19:30:25','admin',NULL,'A012'),(53,42,'AJI MORRON VERDE',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,4,'LIBRA','2026-11-24 19:30:25','2026-11-24 19:30:25','admin',NULL,'A012'),(54,43,'HUEVO BLANCO',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-11-30 15:48:50','2026-11-30 15:48:50','admin',NULL,'A012'),(55,43,'HUEVO BLANCO',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-11-30 15:48:50','2026-11-30 15:48:50','admin',NULL,'A012'),(56,44,'PAN DE TRIGO',1,'ALMCEN  PRINCIPAL',0.00,0.00,999999.00,1,'UNIDAD','2026-12-01 17:55:20','2026-12-01 17:55:20','admin',NULL,'A012'),(57,44,'PAN DE TRIGO',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,999999.00,1,'UNIDAD','2026-12-01 17:55:20','2026-12-01 17:55:20','admin',NULL,'A012'),(58,9,'CERVESA PRESIDENTE PQ',1,'ALMCEN  PRINCIPAL',224.00,0.00,999999.00,1,'UNIDAD','2026-12-02 21:58:11','2026-12-02 21:58:11','admin',NULL,'A012'),(59,9,'CERVESA PRESIDENTE PQ',2,'DISPONIBLE PARA LA VENTA',38.00,0.00,999999.00,1,'UNIDAD','2026-12-02 21:58:11','2026-12-02 21:58:11','admin',NULL,'A012'),(60,45,'DEPÃ“SITO CASCO DE CERVEZA',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,1,'UNIDAD','2026-12-01 21:42:34',NULL,'sistema',NULL,''),(61,45,'DEPÃ“SITO CASCO DE CERVEZA',1,'ALMCEN  PRINCIPAL',0.00,0.00,0.00,1,'UNIDAD','2026-12-01 21:42:34',NULL,'sistema',NULL,''),(62,46,'DEPÃ“SITO GARRAFÃ“N DE AGUA',2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,1,'UNIDAD','2026-12-01 20:44:46',NULL,'sistema',NULL,''),(63,46,'DEPÃ“SITO GARRAFÃ“N DE AGUA',1,'ALMCEN  PRINCIPAL',0.00,0.00,0.00,1,'UNIDAD','2026-12-01 20:44:46',NULL,'sistema',NULL,'');
/*!40000 ALTER TABLE `articulo_almacen` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `articulo_clasificacion_abc`
--

DROP TABLE IF EXISTS `articulo_clasificacion_abc`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `articulo_clasificacion_abc` (
  `articulo` int NOT NULL,
  `clase` char(1) NOT NULL,
  `clase_valor` char(1) DEFAULT NULL,
  `clase_rotacion` char(1) DEFAULT NULL,
  `sin_movimiento` bit(1) NOT NULL DEFAULT b'0',
  `ventas` decimal(14,2) NOT NULL DEFAULT '0.00',
  `facturas` int NOT NULL DEFAULT '0',
  `unidades` decimal(14,2) NOT NULL DEFAULT '0.00',
  `porciento_valor` decimal(7,4) NOT NULL DEFAULT '0.0000',
  `porciento_rotacion` decimal(7,4) NOT NULL DEFAULT '0.0000',
  `fecha_desde` date NOT NULL,
  `fecha_hasta` date NOT NULL,
  `fecha_calculo` datetime NOT NULL,
  `dias_con_datos` int NOT NULL DEFAULT '0',
  `demanda_diaria` decimal(12,4) NOT NULL DEFAULT '0.0000',
  `minimo_sugerido` decimal(12,2) DEFAULT NULL,
  `maximo_sugerido` decimal(12,2) DEFAULT NULL,
  PRIMARY KEY (`articulo`),
  KEY `idx_abc_clase` (`clase`),
  CONSTRAINT `fk_abc_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `articulo_clasificacion_abc`
--

LOCK TABLES `articulo_clasificacion_abc` WRITE;
/*!40000 ALTER TABLE `articulo_clasificacion_abc` DISABLE KEYS */;
INSERT INTO `articulo_clasificacion_abc` VALUES (1,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',11,0.0000,NULL,NULL),(2,'A','B','A',_binary '\0',593.21,7,10.00,4.6571,8.5366,'2026-09-05','2026-12-03','2026-12-04 16:29:39',14,0.7143,8.00,14.00),(3,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(4,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(5,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(6,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(7,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(9,'A','A','A',_binary '\0',5974.57,9,94.00,46.9043,10.9756,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,5.5294,56.00,95.00),(12,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(27,'A','B','A',_binary '\0',521.18,8,41.00,4.0916,9.7561,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,2.4118,25.00,42.00),(31,'C','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(32,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(33,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',11,0.0000,NULL,NULL),(34,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',11,0.0000,NULL,NULL),(35,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',11,0.0000,NULL,NULL),(36,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.0000,NULL,NULL),(37,'A','A','B',_binary '\0',1521.18,4,7.00,11.9423,4.8780,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,0.4118,5.00,8.00),(38,'A','A','A',_binary '\0',1553.00,22,26.00,12.1921,26.8293,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,1.5294,16.00,27.00),(39,'A','A','A',_binary '\0',1464.66,26,42.00,11.4985,31.7073,'2026-09-05','2026-12-03','2026-12-04 16:29:39',17,2.4706,25.00,43.00),(40,'B','C','B',_binary '\0',210.00,3,6.00,1.6486,3.6585,'2026-09-05','2026-12-03','2026-12-04 16:29:39',11,0.5455,5.00,11.00),(41,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',10,0.0000,NULL,NULL),(42,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',10,0.0000,NULL,NULL),(43,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',4,0.0000,NULL,NULL),(44,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',3,0.0000,NULL,NULL),(45,'B','B','C',_binary '\0',900.00,3,3.00,7.0656,3.6585,'2026-09-05','2026-12-03','2026-12-04 16:29:39',3,1.0000,9.00,19.00),(46,'N','C','C',_binary '',0.00,0,0.00,0.0000,0.0000,'2026-09-05','2026-12-03','2026-12-04 16:29:39',3,0.0000,NULL,NULL);
/*!40000 ALTER TABLE `articulo_clasificacion_abc` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `articulo_empaque`
--

DROP TABLE IF EXISTS `articulo_empaque`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `articulo_empaque` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `articulo` int NOT NULL,
  `nombre_articulo` varchar(60) DEFAULT NULL,
  `unidad_empaque` int NOT NULL,
  `nombre_empaque` varchar(25) DEFAULT NULL,
  `descripcion_empaque` varchar(60) DEFAULT NULL,
  `factor_conversion` decimal(12,2) NOT NULL DEFAULT '1.00',
  `codigo_barra` varchar(50) DEFAULT NULL,
  `precio_compra` decimal(12,2) DEFAULT NULL,
  `precio_venta` decimal(12,2) DEFAULT NULL,
  `se_compra_en` tinyint(1) DEFAULT '0',
  `se_vende_en` tinyint(1) DEFAULT '0',
  `es_empaque_base` tinyint(1) DEFAULT '0',
  `estado` tinyint(1) DEFAULT '1',
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `creado_por` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_art_emp_codigo_barra` (`codigo_barra`),
  KEY `idx_art_emp_articulo` (`articulo`),
  KEY `fk_articulo_empaque_unidad_idx` (`unidad_empaque`),
  CONSTRAINT `fk_articulo_empaque_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`) ON DELETE CASCADE,
  CONSTRAINT `fk_articulo_empaque_unidad` FOREIGN KEY (`unidad_empaque`) REFERENCES `unidad` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=97 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `articulo_empaque`
--

LOCK TABLES `articulo_empaque` WRITE;
/*!40000 ALTER TABLE `articulo_empaque` DISABLE KEYS */;
INSERT INTO `articulo_empaque` VALUES (51,33,'ACEITE CRISOL',1,'UNIDAD','TERMO',1.00,'7100',60.00,80.00,0,1,1,1,NULL,'admin'),(52,33,'ACEITE CRISOL',3,'CAJA','CAJA',10.00,'7001',600.00,800.00,1,1,0,1,NULL,'admin'),(53,1,'SALSA LINDA DE 1 KG',1,'UNIDAD','LATA',1.00,'2102',50.00,60.00,1,1,1,1,NULL,'admin'),(54,32,'SALAMI ESTELAR',1,'UNIDAD','UNIDAD',1.00,'2001',250.00,300.00,1,1,1,1,NULL,'admin'),(55,32,'SALAMI ESTELAR',2,'PAQUETE','PAQUETE',5.00,'20002',1250.00,1500.00,1,0,0,1,NULL,'admin'),(62,2,'LECHE RICA LISTA MIL',1,'UNIDAD','CAJITA DE 1L',1.00,'20009',75.95,70.00,0,1,1,1,NULL,'admin'),(63,2,'LECHE RICA LISTA MIL',3,'CAJA','CAJA DE 20',10.00,'200010',759.50,700.00,1,1,0,1,NULL,'admin'),(64,2,'LECHE RICA LISTA MIL',2,'PAQUETE','PAQUETE DE  5',5.00,'200011',379.75,300.00,1,1,0,1,NULL,'admin'),(65,32,'SALAMI ESTELAR',7,'FALDO','FALDO',4.00,'200012',1600.00,1800.00,1,1,0,1,NULL,'admin'),(66,34,'ARROZ LA GARZA DE 1LBS',1,'UNIDAD','UNIDAD',1.00,'1001',25.00,30.00,1,1,1,1,NULL,'admin'),(67,34,'ARROZ LA GARZA DE 1LBS',7,'FALDO','FALDO',10.00,'1002',250.00,300.00,1,0,0,1,NULL,'admin'),(68,4,'SAZON RANCHERO',1,'UNIDAD','UNIDAD',1.00,'2000000000688',10.00,15.00,1,1,1,1,NULL,'admin'),(69,6,'ARROZ PINCO DE 1LB',1,'UNIDAD','UNIDAD',1.00,'2000000000695',25.00,30.00,0,1,1,1,NULL,'admin'),(70,6,'ARROZ PINCO DE 1LB',5,'SACO','SACO',300.00,'30012',7500.00,9000.00,1,0,0,1,NULL,'admin'),(71,5,'LECHE NIDO',1,'UNIDAD','Lata de  100 gramo',1.00,'1321',35.00,45.00,0,1,1,1,NULL,'admin'),(72,5,'LECHE NIDO DE UN LT',3,'CAJA','CAJA',15.00,'1231',525.00,675.00,1,0,0,1,NULL,'admin'),(73,3,'SOPITA DOÃ‘A GALLINA',6,'SOBRE','SOBRE',1.00,'3331',10.00,15.00,0,1,1,1,NULL,'admin'),(74,3,'SOPITA DOÃ‘A GALLINA',3,'CAJA','CAJA',48.00,'33321',480.00,720.00,1,1,0,1,NULL,'admin'),(75,7,'PLATANO VERDE',1,'UNIDAD','UNIDAD',1.00,'2000000000756',12.00,20.00,1,1,1,NULL,NULL,'admin'),(76,12,'BERENJENA MORADA',1,'UNIDAD','UNIDAD',1.00,'3212',15.00,20.00,1,1,1,NULL,NULL,'admin'),(77,35,'MALAGUETA DE LA INDIA',1,'UNIDAD','FUNDITA DE 1GRM',1.00,'11000',10.00,15.00,1,1,1,NULL,NULL,'admin'),(78,36,'GUINEO VERDE',1,'UNIDAD','UNIDAD',1.00,'2132',5.00,8.00,1,1,1,NULL,NULL,'admin'),(79,36,'GUINEO VERDE',3,'CAJA','CAJA DE X20',20.00,'36214',100.00,160.00,1,1,0,NULL,NULL,'admin'),(80,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,'UNIDAD','PAQUETE',1.00,'13214',200.00,250.00,1,1,1,NULL,NULL,'admin'),(81,37,'CAFE SANTO DOMINGO DE 1/2 LB',3,'CAJA','CAJA',10.00,'1321463',2000.00,2500.00,1,1,0,NULL,NULL,'admin'),(82,38,'MANZANA ROJA',1,'UNIDAD',NULL,1.00,'2000000000824',50.00,70.00,1,1,1,NULL,NULL,'admin'),(83,39,'TOMATE BACELO',4,'LIBRA',NULL,1.00,'2000000000831',25.00,35.00,1,1,1,NULL,NULL,'admin'),(84,40,'YUCA ROJA',4,'LIBRA',NULL,1.00,'2000000000848',25.00,35.00,1,1,1,NULL,NULL,'admin'),(85,41,'PAPA BLANCA',4,'LIBRA',NULL,1.00,'2000000000855',50.00,60.00,1,1,1,NULL,NULL,'admin'),(86,31,'QUESO GEO',4,'LIBRA',NULL,1.00,'2000000000862',10.00,15.00,1,1,1,NULL,NULL,'admin'),(87,27,'FOSFORO',1,'UNIDAD','CAJITA',1.00,'2000000000879',10.00,15.00,0,1,1,NULL,NULL,'admin'),(88,27,'FOSFORO',2,'PAQUETE','PAQUETE X20',20.00,'54214',200.00,300.00,1,1,0,NULL,NULL,'admin'),(89,42,'AJI MORRON VERDE',4,'LIBRA',NULL,1.00,'2000000000893',15.00,20.00,1,1,1,NULL,NULL,'admin'),(90,43,'HUEVO BLANCO',1,'UNIDAD',NULL,1.00,'2000000000909',8.00,10.00,1,1,1,NULL,NULL,'admin'),(91,44,'PAN DE TRIGO',1,'UNIDAD',NULL,1.00,'2000000000916',100.00,130.00,1,1,1,NULL,NULL,'admin'),(92,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',NULL,1.00,NULL,55.00,75.00,1,1,1,NULL,NULL,'admin'),(93,45,'DEPÃ“SITO CASCO DE CERVEZA',1,'UNIDAD',NULL,1.00,NULL,0.00,300.00,0,1,1,1,'2026-12-01 20:44:46','sistema'),(94,46,'DEPÃ“SITO GARRAFÃ“N DE AGUA',1,'UNIDAD',NULL,1.00,NULL,0.00,150.00,0,1,1,1,'2026-12-01 20:44:46','sistema'),(96,9,'CERVESA PRESIDENTE PQ',3,'CAJA','caja',12.00,NULL,660.00,900.00,1,1,0,NULL,NULL,'admin');
/*!40000 ALTER TABLE `articulo_empaque` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bitacora_acceso`
--

DROP TABLE IF EXISTS `bitacora_acceso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bitacora_acceso` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` datetime NOT NULL,
  `usuario` varchar(60) NOT NULL,
  `codigo_usuario` int DEFAULT NULL,
  `evento` varchar(25) NOT NULL,
  `detalle` varchar(200) DEFAULT NULL,
  `ip` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_bitacora_acceso_fecha` (`fecha`),
  KEY `idx_bitacora_acceso_usuario` (`usuario`,`fecha`),
  KEY `fk_bitacora_acceso_usuario` (`codigo_usuario`),
  CONSTRAINT `fk_bitacora_acceso_usuario` FOREIGN KEY (`codigo_usuario`) REFERENCES `usuario` (`codigo`) ON DELETE SET NULL
) ENGINE=InnoDB AUTO_INCREMENT=83 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bitacora_acceso`
--

LOCK TABLES `bitacora_acceso` WRITE;
/*!40000 ALTER TABLE `bitacora_acceso` DISABLE KEYS */;
INSERT INTO `bitacora_acceso` VALUES (1,'2026-12-04 09:21:02','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(2,'2026-12-04 09:21:18','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(3,'2026-12-04 09:21:24','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(4,'2026-12-04 09:21:35','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(5,'2026-12-04 09:21:41','prueba1',2,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(6,'2026-12-04 09:21:48','prueba1',2,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(7,'2026-12-04 09:21:55','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(8,'2026-12-04 09:22:16','prueba1',2,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(9,'2026-12-04 09:22:25','jose',NULL,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(10,'2026-12-04 09:22:51','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(11,'2026-12-04 09:23:11','ramon',NULL,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· usuario no existe','0:0:0:0:0:0:0:1'),(12,'2026-12-04 09:23:26','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· clave incorrecta','0:0:0:0:0:0:0:1'),(13,'2026-12-04 09:23:32','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· clave incorrecta','0:0:0:0:0:0:0:1'),(14,'2026-12-04 09:23:47','nino',3,'AUTORIZACION','AnulaciÃ³n de factura Â· cajero: prueba1','0:0:0:0:0:0:0:1'),(15,'2026-12-04 09:24:48','prueba1',2,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(16,'2026-12-04 09:24:54','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(17,'2026-12-04 09:26:58','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(18,'2026-12-04 09:27:05','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(19,'2026-12-04 09:27:15','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(20,'2026-12-04 09:48:25','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(21,'2026-12-04 09:48:57','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(22,'2026-12-04 09:49:48','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· clave incorrecta','0:0:0:0:0:0:0:1'),(23,'2026-12-04 09:49:50','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· clave incorrecta','0:0:0:0:0:0:0:1'),(24,'2026-12-04 09:49:52','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· clave incorrecta','0:0:0:0:0:0:0:1'),(25,'2026-12-04 09:49:52','nino',3,'BLOQUEADO','Bloqueado 15 min por claves de supervisor incorrectas en el POS','0:0:0:0:0:0:0:1'),(26,'2026-12-04 09:49:54','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· bloqueado','0:0:0:0:0:0:0:1'),(27,'2026-12-04 09:49:55','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· bloqueado','0:0:0:0:0:0:0:1'),(28,'2026-12-04 09:49:58','nino',3,'AUTORIZACION_FALLIDA','AnulaciÃ³n de factura Â· cajero: prueba1 Â· bloqueado','0:0:0:0:0:0:0:1'),(29,'2026-12-04 10:17:06','admin',1,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(30,'2026-12-04 10:18:27','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(31,'2026-12-04 10:21:13','admin',1,'SESION_VENCIDA','2 minutos sin uso','0:0:0:0:0:0:0:1'),(32,'2026-12-04 10:21:23','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(33,'2026-12-04 10:43:32','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(34,'2026-12-04 10:43:43','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(35,'2026-12-04 11:03:14','admin',1,'SESION_VENCIDA','15 minutos sin uso','0:0:0:0:0:0:0:1'),(36,'2026-12-04 12:48:41','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(37,'2026-12-04 12:49:30','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(38,'2026-12-04 12:49:46','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(39,'2026-12-04 12:49:56','prueba1',2,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(40,'2026-12-04 12:50:09','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(41,'2026-12-04 13:13:26','prueba1',2,'SESION_VENCIDA','15 minutos sin uso','0:0:0:0:0:0:0:1'),(42,'2026-12-04 13:55:12','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(43,'2026-12-04 14:05:57','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(44,'2026-12-04 14:06:22','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(45,'2026-12-04 14:07:18','nino',3,'AUTORIZACION','AnulaciÃ³n de factura Â· cajero: prueba1','0:0:0:0:0:0:0:1'),(46,'2026-12-04 14:11:51','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(47,'2026-12-04 14:18:18','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(48,'2026-12-04 14:20:27','prueba1',2,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(49,'2026-12-04 14:20:34','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(50,'2026-12-04 14:23:39','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(51,'2026-12-04 14:23:46','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(52,'2026-12-04 14:24:27','prueba1',2,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(53,'2026-12-04 14:24:33','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(54,'2026-12-04 14:24:44','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(55,'2026-12-04 14:25:20','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(56,'2026-12-04 14:26:01','prueba1',2,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(57,'2026-12-04 14:26:07','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(58,'2026-12-04 14:30:56','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(59,'2026-12-04 14:31:05','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(60,'2026-12-04 14:32:19','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(61,'2026-12-04 14:48:50','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(62,'2026-12-04 14:49:59','nino',3,'AUTORIZACION','Venta de lote vencido Â· cajero: admin','0:0:0:0:0:0:0:1'),(63,'2026-12-04 14:52:47','admin',1,'PERMISOS_CAMBIADOS','Cajero: âˆ’Ver clientes','0:0:0:0:0:0:0:1'),(64,'2026-12-04 14:53:13','prueba1',2,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(65,'2026-12-04 15:10:11','admin',1,'PERMISOS_CAMBIADOS','Cajero: +Ver facturas de compra y recibos de egreso; +Ver artÃ­culos y existencias','0:0:0:0:0:0:0:1'),(66,'2026-12-04 15:12:21','admin',1,'PERMISOS_CAMBIADOS','Cajero: +Ver clientes; âˆ’Ver facturas de compra y recibos de egreso; âˆ’Ver artÃ­culos y existencias','0:0:0:0:0:0:0:1'),(67,'2026-12-04 15:40:53','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(68,'2026-12-04 15:45:03','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(69,'2026-12-04 15:45:32','admin',1,'PERMISOS_CAMBIADOS','Cajero: +Consultar ajustes, mermas, entradas, salidas, traslados, conteos, lotes y envases','0:0:0:0:0:0:0:1'),(70,'2026-12-04 15:46:18','admin',1,'PERMISOS_CAMBIADOS','Cajero: âˆ’Consultar ajustes, mermas, entradas, salidas, traslados, conteos, lotes y envases','0:0:0:0:0:0:0:1'),(71,'2026-12-04 16:00:57','admin',1,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(72,'2026-12-04 16:01:04','auditor',4,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(73,'2026-12-04 16:01:13','auditor',4,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(75,'2026-12-04 16:05:50','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(76,'2026-12-04 16:07:40','auditor',4,'CLAVE_INCORRECTA','Inicio de sesiÃ³n','0:0:0:0:0:0:0:1'),(77,'2026-12-04 16:07:50','auditor',4,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(79,'2026-12-04 16:20:30','auditor',4,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(80,'2026-12-04 16:21:26','auditor',4,'SALIDA',NULL,'0:0:0:0:0:0:0:1'),(81,'2026-12-04 16:26:25','admin',1,'ENTRADA',NULL,'0:0:0:0:0:0:0:1'),(82,'2026-12-04 16:27:56','nino',3,'AUTORIZACION','Venta de lote vencido Â· cajero: admin','0:0:0:0:0:0:0:1');
/*!40000 ALTER TABLE `bitacora_acceso` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `caja_chica`
--

DROP TABLE IF EXISTS `caja_chica`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `caja_chica` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `punto_de_venta` varchar(45) NOT NULL,
  `fecha_apertura` datetime NOT NULL,
  `monto_apertura` decimal(12,2) NOT NULL,
  `fecha_cierre` datetime DEFAULT NULL,
  `monto_cierre` decimal(12,2) DEFAULT NULL,
  `monto_cierre_esperado` decimal(12,2) DEFAULT NULL,
  `monto_cierre_real` decimal(12,2) DEFAULT NULL,
  `usuario_apertura` varchar(200) NOT NULL,
  `usuario_cierre` varchar(200) DEFAULT NULL,
  `abierta` bit(1) NOT NULL DEFAULT b'1',
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `caja_chica`
--

LOCK TABLES `caja_chica` WRITE;
/*!40000 ALTER TABLE `caja_chica` DISABLE KEYS */;
/*!40000 ALTER TABLE `caja_chica` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `caja_turno`
--

DROP TABLE IF EXISTS `caja_turno`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `caja_turno` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha_apertura` datetime NOT NULL,
  `fecha_cierre` datetime DEFAULT NULL,
  `monto_apertura` decimal(12,2) NOT NULL,
  `monto_cierre_real` decimal(12,2) DEFAULT NULL,
  `ventas_efectivo_esperadas` decimal(12,2) DEFAULT NULL,
  `ventas_tarjeta` decimal(12,2) DEFAULT NULL,
  `ventas_fiado` decimal(12,2) DEFAULT NULL,
  `diferencia` decimal(12,2) DEFAULT NULL,
  `cajero_apertura` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cajero_cierre` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `estado` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `observaciones` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `caja_turno`
--

LOCK TABLES `caja_turno` WRITE;
/*!40000 ALTER TABLE `caja_turno` DISABLE KEYS */;
INSERT INTO `caja_turno` VALUES (1,'2026-11-17 10:09:41','2026-11-20 16:43:15',10000.00,3000.00,2923.00,0.00,NULL,77.00,'Admin','Administrador','CERRADA','Apertura con monto mayor'),(2,'2026-11-20 16:43:31','2026-11-23 10:06:25',1500.00,1570.00,1570.00,0.00,NULL,0.00,'Admin','Administrador','CERRADA','Apertura con monto mayor'),(3,'2026-11-23 10:06:35','2026-12-03 16:48:26',2000.00,93990.00,93990.60,0.00,NULL,-0.60,'Admin','admin','CERRADA','Apertura con monto mayor'),(4,'2026-12-03 16:49:01','2026-12-03 16:55:17',15000.00,17325.00,17325.00,0.00,NULL,0.00,'admin','admin','CERRADA','Apertura con monto mayor'),(5,'2026-12-03 17:09:01','2026-12-04 08:58:25',1500.00,1650.00,1605.00,0.00,NULL,45.00,'admin','NINO ALMONTE','CERRADA','Apertura con monto mayor'),(6,'2026-12-04 09:22:59',NULL,1500.00,NULL,NULL,NULL,NULL,NULL,'Cajero',NULL,'Abierta','Apertura con monto mayor');
/*!40000 ALTER TABLE `caja_turno` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categoria`
--

DROP TABLE IF EXISTS `categoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categoria` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(45) NOT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creada_por` varchar(50) DEFAULT NULL,
  `habilitada` bit(1) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categoria`
--

LOCK TABLES `categoria` WRITE;
/*!40000 ALTER TABLE `categoria` DISABLE KEYS */;
INSERT INTO `categoria` VALUES (1,'VÃ­veres','2026-11-19 21:41:33','sistema',_binary ''),(2,'Bebidas','2026-11-19 21:41:33','sistema',_binary ''),(3,'Cervezas y Licores','2026-11-19 21:41:33','sistema',_binary ''),(4,'LÃ¡cteos y Huevos','2026-11-19 21:41:33','sistema',_binary ''),(5,'Embutidos y Carnes','2026-11-19 21:41:33','sistema',_binary ''),(6,'Frutas y Vegetales','2026-11-19 21:41:33','sistema',_binary ''),(7,'PanaderÃ­a','2026-11-19 21:41:33','sistema',_binary ''),(8,'Picaderas y Dulces','2026-11-19 21:41:33','sistema',_binary ''),(9,'Limpieza','2026-11-19 21:41:33','sistema',_binary ''),(10,'Higiene Personal','2026-11-19 21:41:33','sistema',_binary ''),(11,'Cigarrillos','2026-11-19 21:41:33','sistema',_binary ''),(12,'Otros','2026-11-19 21:41:33','sistema',_binary '');
/*!40000 ALTER TABLE `categoria` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cliente`
--

DROP TABLE IF EXISTS `cliente`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cliente` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(150) DEFAULT NULL,
  `cedula` varchar(20) DEFAULT NULL,
  `celular` varchar(15) DEFAULT NULL,
  `direccion` varchar(200) DEFAULT NULL,
  `lugar_de_trabajo` varchar(150) DEFAULT NULL,
  `actualizado_por` varchar(90) DEFAULT NULL,
  `referencia` varchar(45) DEFAULT NULL,
  `fecha_creacion` datetime DEFAULT NULL,
  `creado_por` varchar(90) DEFAULT NULL,
  `fecha_actualizacion` datetime DEFAULT NULL,
  `habilitado` bit(1) DEFAULT NULL,
  `limite_credito` decimal(12,2) DEFAULT NULL,
  `balance` decimal(12,2) NOT NULL DEFAULT '0.00',
  `apodo` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cliente`
--

LOCK TABLES `cliente` WRITE;
/*!40000 ALTER TABLE `cliente` DISABLE KEYS */;
INSERT INTO `cliente` VALUES (13,'PUBLICO GENERAL','00','00','EMPRESA','EMPRESA',NULL,'EMPRESA','2025-09-07 10:35:40',NULL,'2025-09-07 10:35:40',_binary '',NULL,0.00,NULL),(14,'MAXIMILIANO ALMONTE RODRIGUEZ','034-0044420-8','809-280-7944','Las colinas santiago  c/29 #5','cementosc ibao','Admin','nino','2026-08-25 10:02:58',NULL,'2026-11-16 14:38:01',_binary '',5000.00,1575.00,NULL),(15,'JOSE ALMANZAR','0000','809-280-4521','25-10 LAS COLINAS SANTIAGO','','Admin','','2026-09-11 11:03:35',NULL,'2026-11-12 09:42:05',_binary '',NULL,30.00,NULL),(16,'RAMON PERZ','','','CLLE 29 CASA 5 LAS COLINAS','',NULL,'','2026-10-28 17:54:01',NULL,'2026-10-28 17:54:01',_binary '',NULL,0.00,NULL);
/*!40000 ALTER TABLE `cliente` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `condicion_pago`
--

DROP TABLE IF EXISTS `condicion_pago`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `condicion_pago` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(45) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `condicion_pago`
--

LOCK TABLES `condicion_pago` WRITE;
/*!40000 ALTER TABLE `condicion_pago` DISABLE KEYS */;
INSERT INTO `condicion_pago` VALUES (1,'DE CONTADO'),(2,'CREDITO');
/*!40000 ALTER TABLE `condicion_pago` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `configuracion`
--

DROP TABLE IF EXISTS `configuracion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `configuracion` (
  `id` int NOT NULL DEFAULT '1',
  `nombre_empresa` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT 'Mi Empresa',
  `rnc` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `almacen_entrada_id` int DEFAULT NULL,
  `almacen_venta_id` int DEFAULT NULL,
  `permitir_cambio_almacen` tinyint(1) DEFAULT '0',
  `abc_dias_periodo` int NOT NULL DEFAULT '90',
  `abc_limite_a` decimal(5,2) NOT NULL DEFAULT '80.00',
  `abc_limite_b` decimal(5,2) NOT NULL DEFAULT '95.00',
  `abc_dias_nuevo` int NOT NULL DEFAULT '30',
  `abc_ultimo_calculo` datetime DEFAULT NULL,
  `abc_dias_reposicion` int NOT NULL DEFAULT '7',
  `abc_seguridad_a` int NOT NULL DEFAULT '3',
  `abc_seguridad_b` int NOT NULL DEFAULT '2',
  `abc_seguridad_c` int NOT NULL DEFAULT '1',
  `abc_compra_a` int NOT NULL DEFAULT '7',
  `abc_compra_b` int NOT NULL DEFAULT '10',
  `abc_compra_c` int NOT NULL DEFAULT '15',
  `abc_conteo_dias_a` int NOT NULL DEFAULT '7',
  `abc_conteo_dias_b` int NOT NULL DEFAULT '30',
  `abc_conteo_dias_c` int NOT NULL DEFAULT '90',
  `abc_conteo_por_dia` int NOT NULL DEFAULT '10',
  PRIMARY KEY (`id`),
  KEY `fk_config_almacen_entrada` (`almacen_entrada_id`),
  KEY `fk_config_almacen_venta` (`almacen_venta_id`),
  CONSTRAINT `fk_config_almacen_entrada` FOREIGN KEY (`almacen_entrada_id`) REFERENCES `almacen` (`codigo`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_config_almacen_venta` FOREIGN KEY (`almacen_venta_id`) REFERENCES `almacen` (`codigo`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `configuracion`
--

LOCK TABLES `configuracion` WRITE;
/*!40000 ALTER TABLE `configuracion` DISABLE KEYS */;
INSERT INTO `configuracion` VALUES (1,'Mi Empresa S.R.L.',NULL,NULL,NULL,0,90,80.00,95.00,30,'2026-12-04 16:29:39',7,3,2,1,7,10,15,7,30,90,10);
/*!40000 ALTER TABLE `configuracion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `conteo_inventario`
--

DROP TABLE IF EXISTS `conteo_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conteo_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date NOT NULL,
  `fecha_registro` datetime NOT NULL,
  `almacen` int NOT NULL,
  `nombre_almacen` varchar(50) DEFAULT NULL,
  `nombre_usuario` varchar(80) DEFAULT NULL,
  `observacion` varchar(255) DEFAULT NULL,
  `articulos` int NOT NULL DEFAULT '0',
  `con_diferencia` int NOT NULL DEFAULT '0',
  `ajuste_incremento` int DEFAULT NULL,
  `ajuste_disminucion` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_conteo_ajuste_inc` (`ajuste_incremento`),
  KEY `fk_conteo_ajuste_dis` (`ajuste_disminucion`),
  KEY `idx_conteo_almacen_fecha` (`almacen`,`fecha`),
  CONSTRAINT `fk_conteo_ajuste_dis` FOREIGN KEY (`ajuste_disminucion`) REFERENCES `ajuste_inventario` (`codigo`),
  CONSTRAINT `fk_conteo_ajuste_inc` FOREIGN KEY (`ajuste_incremento`) REFERENCES `ajuste_inventario` (`codigo`),
  CONSTRAINT `fk_conteo_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `conteo_inventario`
--

LOCK TABLES `conteo_inventario` WRITE;
/*!40000 ALTER TABLE `conteo_inventario` DISABLE KEYS */;
INSERT INTO `conteo_inventario` VALUES (1,'2026-11-25','2026-11-25 11:40:54',1,'ALMCEN  PRINCIPAL','ADMIN','Conteo cÃ­clico',3,3,20,21);
/*!40000 ALTER TABLE `conteo_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cuenta_motorista`
--

DROP TABLE IF EXISTS `cuenta_motorista`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cuenta_motorista` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `delivery` int NOT NULL,
  `fecha` datetime NOT NULL,
  `tipo` varchar(30) NOT NULL,
  `monto` decimal(18,2) NOT NULL,
  `liquidacion_delivery` int DEFAULT NULL,
  `descripcion` varchar(300) DEFAULT NULL,
  `nombre_usuario` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_cuenta_motorista_delivery` (`delivery`,`fecha`),
  KEY `idx_cuenta_motorista_liq` (`liquidacion_delivery`),
  CONSTRAINT `fk_cuenta_motorista_delivery` FOREIGN KEY (`delivery`) REFERENCES `delivery` (`codigo`),
  CONSTRAINT `fk_cuenta_motorista_liq` FOREIGN KEY (`liquidacion_delivery`) REFERENCES `liquidacion_delivery` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cuenta_motorista`
--

LOCK TABLES `cuenta_motorista` WRITE;
/*!40000 ALTER TABLE `cuenta_motorista` DISABLE KEYS */;
INSERT INTO `cuenta_motorista` VALUES (1,3,'2026-11-23 10:28:12','FALTANTE',15.00,6,'Faltante liquidaciÃ³n #6','Admin'),(2,3,'2026-11-23 11:34:46','ABONO',-15.00,NULL,'Abono a faltantes: Pago completo','Admin'),(3,2,'2026-12-03 14:41:47','FALTANTE',30.00,8,'Faltante liquidaciÃ³n #8','Admin');
/*!40000 ALTER TABLE `cuenta_motorista` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cuenta_por_cobrar`
--

DROP TABLE IF EXISTS `cuenta_por_cobrar`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cuenta_por_cobrar` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `cliente` int NOT NULL,
  `fecha` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `tipo_movimiento` varchar(30) NOT NULL COMMENT 'FACTURA, RECIBO, ANULACION_FACTURA, DEVOLUCION, AJUSTE_DEBITO, AJUSTE_CREDITO',
  `factura` int DEFAULT NULL,
  `recibo_ingreso` int DEFAULT NULL,
  `numero_documento` varchar(50) DEFAULT NULL,
  `concepto` varchar(255) DEFAULT NULL,
  `debito` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT 'Aumenta lo que debe el cliente',
  `credito` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT 'Disminuye lo que debe el cliente',
  `balance_anterior` decimal(12,2) NOT NULL DEFAULT '0.00',
  `balance_nuevo` decimal(12,2) NOT NULL DEFAULT '0.00',
  `usuario` varchar(100) DEFAULT NULL,
  `fecha_creacion` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`codigo`),
  KEY `idx_cxc_cliente_fecha` (`cliente`,`fecha`),
  KEY `idx_cxc_factura` (`factura`),
  KEY `idx_cxc_recibo` (`recibo_ingreso`),
  CONSTRAINT `fk_cxc_cliente` FOREIGN KEY (`cliente`) REFERENCES `cliente` (`codigo`),
  CONSTRAINT `fk_cxc_factura` FOREIGN KEY (`factura`) REFERENCES `factura_de_venta` (`codigo`),
  CONSTRAINT `fk_cxc_recibo` FOREIGN KEY (`recibo_ingreso`) REFERENCES `recibo_de_ingreso` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=30 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cuenta_por_cobrar`
--

LOCK TABLES `cuenta_por_cobrar` WRITE;
/*!40000 ALTER TABLE `cuenta_por_cobrar` DISABLE KEYS */;
INSERT INTO `cuenta_por_cobrar` VALUES (1,14,'2026-11-17 10:19:44','FACTURA',3,NULL,'FAC-3','Factura a crÃ©dito #3',250.00,0.00,0.00,250.00,'Administrador','2026-11-17 10:19:44'),(2,14,'2026-11-17 10:25:13','RECIBO',3,3,'RI-3','Pago recibo #3 a factura #3',0.00,250.00,250.00,0.00,'Admin','2026-11-17 10:25:13'),(3,14,'2026-11-17 11:43:07','FACTURA',4,NULL,'FAC-4','Factura a crÃ©dito #4',105.00,0.00,0.00,105.00,'Administrador','2026-11-17 11:43:07'),(4,14,'2026-11-17 14:32:11','FACTURA',5,NULL,'FAC-5','Factura a crÃ©dito #5',105.00,0.00,105.00,210.00,'Administrador','2026-11-17 14:32:12'),(5,14,'2026-11-19 14:40:39','FACTURA',10,NULL,'FAC-10','Factura a crÃ©dito #10',350.00,0.00,210.00,560.00,'Administrador','2026-11-19 14:40:39'),(6,14,'2026-11-19 17:05:30','FACTURA',22,NULL,'FAC-22','Factura a crÃ©dito #22',35.00,0.00,560.00,595.00,'Administrador','2026-11-19 17:05:30'),(8,14,'2026-11-19 17:25:48','FACTURA',28,NULL,'FAC-28','Factura a crÃ©dito #28',105.00,0.00,595.00,700.00,'Administrador','2026-11-19 17:25:48'),(9,14,'2026-11-20 08:47:52','FACTURA',35,NULL,'FAC-35','Factura a crÃ©dito #35',70.00,0.00,700.00,770.00,'Administrador','2026-11-20 08:47:52'),(11,14,'2026-11-20 10:35:53','FACTURA',38,NULL,'FAC-38','Factura a crÃ©dito #38',105.00,0.00,770.00,875.00,'Administrador','2026-11-20 10:35:53'),(12,14,'2026-11-20 10:36:22','FACTURA',39,NULL,'FAC-39','Factura a crÃ©dito #39',140.00,0.00,875.00,1015.00,'Administrador','2026-11-20 10:36:22'),(13,14,'2026-11-20 08:18:52','FACTURA',32,NULL,'FAC-32','Factura a crÃ©dito #32',70.00,0.00,1015.00,1085.00,'Admin','2026-11-20 10:58:30'),(14,14,'2026-11-20 15:56:08','FACTURA',60,NULL,'FAC-60','Factura a crÃ©dito #60',35.00,0.00,1085.00,1120.00,'Administrador','2026-11-20 15:56:08'),(15,14,'2026-11-20 16:50:21','FACTURA',67,NULL,'FAC-67','Factura a crÃ©dito #67',140.00,0.00,1120.00,1260.00,'Administrador','2026-11-20 16:50:21'),(17,14,'2026-11-23 10:25:51','FACTURA',71,NULL,'FAC-71','Factura a crÃ©dito #71',70.00,0.00,1260.00,1330.00,'Administrador','2026-11-23 10:25:51'),(18,14,'2026-11-23 14:55:23','FACTURA',79,NULL,'FAC-79','Factura a crÃ©dito #79',70.00,0.00,1330.00,1400.00,'Administrador','2026-11-23 14:55:23'),(19,14,'2026-11-24 14:04:54','FACTURA',91,NULL,'FAC-91','Factura a crÃ©dito #91',15.00,0.00,1400.00,1415.00,'Administrador','2026-11-24 14:04:54'),(20,14,'2026-11-24 14:05:21','FACTURA',92,NULL,'FAC-92','Factura a crÃ©dito #92',70.00,0.00,1415.00,1485.00,'Administrador','2026-11-24 14:05:21'),(21,14,'2026-12-03 11:30:24','FACTURA',101,NULL,'FAC-101','Factura a crÃ©dito #101',1800.00,0.00,1485.00,3285.00,'Administrador','2026-12-03 11:30:24'),(22,14,'2026-12-03 11:35:42','FACTURA',102,NULL,'FAC-102','Factura a crÃ©dito #102',900.00,0.00,3285.00,4185.00,'Administrador','2026-12-03 11:35:42'),(23,14,'2026-12-03 13:56:54','ANULACION_FACTURA',101,NULL,'FAC-101','AnulaciÃ³n factura #101. Motivo: wqewqeq',0.00,1800.00,4185.00,2385.00,'Administrador','2026-12-03 13:56:54'),(24,15,'2026-12-03 16:51:33','FACTURA',109,NULL,'FAC-109','Factura a crÃ©dito #109',30.00,0.00,0.00,30.00,'admin','2026-12-03 16:51:33'),(25,14,'2026-12-03 16:54:38','ANULACION_FACTURA',102,NULL,'FAC-102','AnulaciÃ³n factura #102. Motivo: anulacion de ejemplo',0.00,900.00,2385.00,1485.00,'admin','2026-12-03 16:54:38'),(26,14,'2026-12-04 08:53:23','FACTURA',115,NULL,'FAC-115','Factura a crÃ©dito #115',195.00,0.00,1485.00,1680.00,'Cajero','2026-12-04 08:53:23'),(27,14,'2026-12-04 08:55:15','RECIBO',4,60,'RI-60','Pago recibo #60 a factura #4',0.00,105.00,1680.00,1575.00,'Cajero','2026-12-04 08:55:15'),(28,14,'2026-12-04 08:56:54','DEVOLUCION',5,NULL,'DEV-FAC-5','DevoluciÃ³n factura #5. Motivo: devolucion total',0.00,105.00,1575.00,1470.00,'NINO ALMONTE','2026-12-04 08:56:54'),(29,14,'2026-12-04 16:28:13','FACTURA',118,NULL,'FAC-118','Factura a crÃ©dito #118',105.00,0.00,1470.00,1575.00,'admin','2026-12-04 16:28:13');
/*!40000 ALTER TABLE `cuenta_por_cobrar` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `delivery`
--

DROP TABLE IF EXISTS `delivery`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `delivery` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(80) NOT NULL,
  `celular` varchar(15) NOT NULL,
  `direccion` varchar(80) NOT NULL,
  `fecha` date NOT NULL,
  `habilitado` bit(1) DEFAULT b'1',
  `cedula` varchar(15) DEFAULT NULL,
  `vehiculo` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_delivery_vehiculo_idx` (`vehiculo`),
  CONSTRAINT `fk_delivery_vehiculo` FOREIGN KEY (`vehiculo`) REFERENCES `vehiculo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `delivery`
--

LOCK TABLES `delivery` WRITE;
/*!40000 ALTER TABLE `delivery` DISABLE KEYS */;
INSERT INTO `delivery` VALUES (1,'RAMON ALMONTE','809-251-4521','LAS COLINAS','2026-10-30',_binary '','12',NULL),(2,'JOSE CARRAZCO','000','GURAVITO','2026-08-26',_binary '','1',NULL),(3,'carlos rodriguez','809-542-8754','los salado','2026-11-20',_binary '\0','1',NULL),(4,'YONDY ESTRELLA','809-214-2010','LUGUNA PREITA','2026-11-20',_binary '\0','034-12132514',NULL);
/*!40000 ALTER TABLE `delivery` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `desglose_caja`
--

DROP TABLE IF EXISTS `desglose_caja`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `desglose_caja` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `caja_turno` bigint NOT NULL,
  `denominacion` decimal(10,2) NOT NULL,
  `cantidad` int NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_desglose_caja_turno` (`caja_turno`),
  CONSTRAINT `fk_desglose_caja_turno` FOREIGN KEY (`caja_turno`) REFERENCES `caja_turno` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `desglose_caja`
--

LOCK TABLES `desglose_caja` WRITE;
/*!40000 ALTER TABLE `desglose_caja` DISABLE KEYS */;
/*!40000 ALTER TABLE `desglose_caja` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_ajuste_inventario`
--

DROP TABLE IF EXISTS `detalle_ajuste_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_ajuste_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `ajuste_inventario` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(120) NOT NULL,
  `existencia` decimal(12,2) NOT NULL,
  `cantidad` decimal(12,2) NOT NULL,
  `nueva_existencia` decimal(12,2) NOT NULL,
  `unidad` int NOT NULL,
  `nombre_unidad` varchar(20) DEFAULT NULL,
  `almacen` int DEFAULT NULL,
  `nombre_almacen` varchar(80) DEFAULT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `precio_compra` decimal(12,2) DEFAULT NULL,
  `costo_unitario` decimal(12,2) DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `itbis` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `lote` int DEFAULT NULL,
  `numero_lote` varchar(50) DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_det_ajusute_articulo` (`articulo`),
  KEY `fk_det_ajuste_inventario` (`ajuste_inventario`),
  KEY `fk_det_ajuste_unidad` (`unidad`),
  KEY `fk_det_ajusute_almacen` (`almacen`),
  KEY `fk_det_ajusute_art_empq_idx` (`articulo_empaque`),
  KEY `idx_det_aju_lote` (`lote`),
  CONSTRAINT `fk_det_aju_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_det_ajuste_inventario` FOREIGN KEY (`ajuste_inventario`) REFERENCES `ajuste_inventario` (`codigo`),
  CONSTRAINT `fk_det_ajuste_unidad` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`),
  CONSTRAINT `fk_det_ajusute_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_det_ajusute_art_empq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_det_ajusute_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=27 DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_ajuste_inventario`
--

LOCK TABLES `detalle_ajuste_inventario` WRITE;
/*!40000 ALTER TABLE `detalle_ajuste_inventario` DISABLE KEYS */;
INSERT INTO `detalle_ajuste_inventario` VALUES (1,1,38,'MANZANA ROJA',0.00,10.00,10.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',82,1.00,10.00,50.00,50.00,50.00,0.00,50.00,NULL,NULL,NULL),(18,18,39,'tomate bacelo',0.00,5.00,5.00,4,'LIBRA',2,'DISPONIBLE PARA LA VENTA',83,1.00,5.00,25.00,25.00,125.00,0.00,125.00,186,'L20261119','2026-11-25'),(19,19,2,'LECHE RICA LISTA MIL ',0.00,10.00,10.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',62,1.00,10.00,75.95,75.95,759.50,136.71,896.21,187,'L20261120','2026-12-05'),(20,20,2,'LECHE RICA LISTA MIL',0.00,3.00,3.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',62,1.00,3.00,75.95,75.95,227.85,41.01,268.86,191,'L20261125','2026-12-10'),(21,20,38,'MANZANA ROJA',3.00,33.00,36.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',82,1.00,33.00,50.00,50.00,1650.00,297.00,1947.00,192,'L20261125','2026-12-09'),(22,21,37,'CAFE SANTO DOMINGO DE 1/2 LB',20.00,13.00,7.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',80,1.00,13.00,200.00,200.00,2600.00,0.00,2600.00,NULL,NULL,NULL),(23,22,27,'FOSFORO',122.00,1.00,121.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',87,1.00,1.00,10.00,10.00,10.00,1.80,11.80,NULL,NULL,NULL),(24,23,27,'FOSFORO',121.00,1.00,101.00,1,'PAQUETE',1,'ALMCEN  PRINCIPAL',88,20.00,20.00,200.00,200.00,200.00,36.00,236.00,NULL,NULL,NULL),(25,24,27,'FOSFORO',101.00,2.00,141.00,1,'PAQUETE',1,'ALMCEN  PRINCIPAL',88,20.00,40.00,200.00,200.00,400.00,72.00,472.00,NULL,NULL,NULL),(26,25,38,'MANZANA ROJA',32.00,1.00,33.00,1,'UNIDAD',1,'ALMCEN  PRINCIPAL',82,1.00,1.00,50.00,50.00,50.00,9.00,59.00,193,'L20261204','2026-12-18');
/*!40000 ALTER TABLE `detalle_ajuste_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_conteo_inventario`
--

DROP TABLE IF EXISTS `detalle_conteo_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_conteo_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `conteo` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(120) DEFAULT NULL,
  `clase` char(1) DEFAULT NULL,
  `existencia_sistema` decimal(12,2) NOT NULL,
  `cantidad_contada` decimal(12,2) NOT NULL,
  `diferencia` decimal(12,2) NOT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_det_conteo` (`conteo`),
  KEY `idx_det_conteo_articulo` (`articulo`),
  CONSTRAINT `fk_det_conteo` FOREIGN KEY (`conteo`) REFERENCES `conteo_inventario` (`codigo`),
  CONSTRAINT `fk_det_conteo_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_conteo_inventario`
--

LOCK TABLES `detalle_conteo_inventario` WRITE;
/*!40000 ALTER TABLE `detalle_conteo_inventario` DISABLE KEYS */;
INSERT INTO `detalle_conteo_inventario` VALUES (1,1,2,'LECHE RICA LISTA MIL','A',0.00,3.00,3.00),(2,1,37,'CAFE SANTO DOMINGO DE 1/2 LB','A',20.00,7.00,-13.00),(3,1,38,'MANZANA ROJA','A',3.00,36.00,33.00);
/*!40000 ALTER TABLE `detalle_conteo_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_devolucion_proveedor`
--

DROP TABLE IF EXISTS `detalle_devolucion_proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_devolucion_proveedor` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `devolucion` int NOT NULL,
  `articulo` int NOT NULL,
  `articulo_empaque` int NOT NULL,
  `descripcion_articulo` varchar(250) DEFAULT NULL,
  `cantidad` decimal(12,4) NOT NULL,
  `factor_conversion` decimal(12,4) NOT NULL DEFAULT '1.0000',
  `cantidad_base` decimal(12,4) NOT NULL,
  `costo_unitario` decimal(12,4) NOT NULL DEFAULT '0.0000',
  `porcentaje_itbis` decimal(5,2) NOT NULL DEFAULT '0.00',
  `sub_total` decimal(14,2) NOT NULL DEFAULT '0.00',
  `itbis` decimal(14,2) NOT NULL DEFAULT '0.00',
  `total` decimal(14,2) NOT NULL DEFAULT '0.00',
  `lote` int DEFAULT NULL,
  `numero_lote_nuevo` varchar(50) DEFAULT NULL,
  `fecha_vencimiento_nueva` date DEFAULT NULL,
  `lote_nuevo` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_detdevprov_devolucion` (`devolucion`),
  KEY `fk_detdevprov_articulo` (`articulo`),
  KEY `fk_detdevprov_empaque` (`articulo_empaque`),
  KEY `fk_detdevprov_lote` (`lote`),
  KEY `fk_detdevprov_lote_nuevo` (`lote_nuevo`),
  CONSTRAINT `fk_detdevprov_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_detdevprov_devolucion` FOREIGN KEY (`devolucion`) REFERENCES `devolucion_proveedor` (`codigo`),
  CONSTRAINT `fk_detdevprov_empaque` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_detdevprov_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_detdevprov_lote_nuevo` FOREIGN KEY (`lote_nuevo`) REFERENCES `lote` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_devolucion_proveedor`
--

LOCK TABLES `detalle_devolucion_proveedor` WRITE;
/*!40000 ALTER TABLE `detalle_devolucion_proveedor` DISABLE KEYS */;
/*!40000 ALTER TABLE `detalle_devolucion_proveedor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_entrada_inventario`
--

DROP TABLE IF EXISTS `detalle_entrada_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_entrada_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `entrada_inventario` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(250) CHARACTER SET latin1 COLLATE latin1_swedish_ci NOT NULL,
  `cantidad_recibida` decimal(12,2) DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `unidad` int DEFAULT NULL,
  `nombre_unidad` varchar(15) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `cantidad_pedida` decimal(12,2) DEFAULT NULL,
  `cantidad_pendiente` decimal(12,2) DEFAULT NULL,
  `precio_compra` decimal(12,2) DEFAULT NULL,
  `costo_unitario` decimal(12,2) DEFAULT NULL,
  `existencia_actual` decimal(12,2) DEFAULT NULL,
  `nueva_existencia` decimal(12,2) DEFAULT NULL,
  `precio_venta` decimal(12,2) DEFAULT NULL,
  `almacen` int DEFAULT NULL,
  `nombre_almacen` varchar(50) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `itbis` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `lote` int DEFAULT NULL,
  `numero_lote` varchar(50) DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_det_entrada_inv_articulo` (`articulo`) USING BTREE,
  KEY `fk_det_entrada_inv_entrada_inv` (`entrada_inventario`) USING BTREE,
  KEY `fk_det_entrada_inv_unidad` (`unidad`) USING BTREE,
  KEY `detalle_entrada_inventario_ibfk_5` (`almacen`),
  KEY `fk_ent_det_inv_art_empq_idx` (`articulo_empaque`),
  KEY `idx_det_ent_lote` (`lote`),
  CONSTRAINT `fk_det_ent_inv_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_det_ent_inv_entrada` FOREIGN KEY (`entrada_inventario`) REFERENCES `entrada_inventario` (`codigo`),
  CONSTRAINT `fk_det_ent_inv_unidad` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`),
  CONSTRAINT `fk_det_ent_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_ent_det_inv_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_ent_det_inv_art_empq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=117 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_entrada_inventario`
--

LOCK TABLES `detalle_entrada_inventario` WRITE;
/*!40000 ALTER TABLE `detalle_entrada_inventario` DISABLE KEYS */;
INSERT INTO `detalle_entrada_inventario` VALUES (1,1,39,'tomate bacelo',20.00,1.00,20.00,4,'LIBRA',83,0.00,0.00,25.00,25.00,0.00,20.00,NULL,1,'ALMCEN  PRINCIPAL',500.00,90.00,590.00,1,'L20261117','2026-11-23'),(2,2,39,'tomate bacelo',20.00,1.00,20.00,4,'LIBRA',83,20.00,0.00,25.00,25.00,0.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,1,'L20261117','2026-11-23'),(3,3,38,'MANZANA ROJA',10.00,1.00,10.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,0.00,10.00,NULL,1,'ALMCEN  PRINCIPAL',50.00,0.00,50.00,2,'L20261117','2026-12-01'),(4,4,38,'MANZANA ROJA',10.00,1.00,10.00,1,'UNIDAD',82,10.00,0.00,50.00,50.00,0.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,2,'L20261117','2026-12-01'),(5,5,37,'CAFE SANTO DOMINGO DE 1/2 LB',3.00,10.00,30.00,3,'CAJA',81,0.00,0.00,2000.00,2000.00,0.00,30.00,NULL,1,'ALMCEN  PRINCIPAL',6000.00,1080.00,7080.00,NULL,NULL,NULL),(6,6,37,'CAFE SANTO DOMINGO DE 1/2 LB',10.00,1.00,20.00,1,'UNIDAD',80,10.00,0.00,200.00,200.00,0.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(7,7,38,'MANZANA ROJA',3.00,1.00,3.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,8.00,11.00,NULL,1,'ALMCEN  PRINCIPAL',150.00,27.00,177.00,2,'L20261117','2026-12-01'),(44,36,39,'tomate bacelo',1.00,1.00,1.00,4,'LIBRA',83,0.00,0.00,25.00,25.00,1.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,0.00,35.00,1,'L20261117','2026-11-23'),(45,36,37,'CAFE SANTO DOMINGO DE 1/2 LB',1.00,1.00,1.00,1,'UNIDAD',80,0.00,0.00,200.00,200.00,27.00,28.00,NULL,2,'DISPONIBLE PARA LA VENTA',250.00,38.14,250.00,NULL,NULL,NULL),(82,65,39,'tomate bacelo',5.00,1.00,5.00,4,'LIBRA',83,0.00,0.00,25.00,25.00,0.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',125.00,0.00,125.00,186,'L20261119','2026-11-25'),(83,66,2,'LECHE RICA LISTA MIL ',10.00,1.00,10.00,1,'UNIDAD',62,0.00,0.00,75.95,75.95,0.00,10.00,NULL,1,'ALMCEN  PRINCIPAL',759.50,136.71,896.21,187,'L20261120','2026-12-05'),(84,67,2,'LECHE RICA LISTA MIL ',5.00,1.00,5.00,1,'UNIDAD',62,5.00,0.00,75.95,75.95,0.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,187,'L20261120','2026-12-05'),(85,68,39,'tomate bacelo',20.00,1.00,20.00,4,'LIBRA',83,0.00,0.00,25.00,25.00,0.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',500.00,0.00,500.00,188,'L20261120','2026-11-26'),(86,69,2,'LECHE RICA LISTA MIL ',1.00,1.00,1.00,1,'UNIDAD',62,0.00,0.00,75.95,75.95,7.00,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,10.68,70.00,187,'L20261120','2026-12-05'),(87,70,38,'MANZANA ROJA',50.00,1.00,1.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,0.00,50.00,70.00,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,189,'L20261120','2026-12-04'),(88,71,2,'LECHE RICA LISTA MIL ',1.00,1.00,1.00,1,'UNIDAD',62,1.00,0.00,75.95,75.95,0.00,1.00,NULL,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,187,'L20261120','2026-12-05'),(89,72,2,'LECHE RICA LISTA MIL ',4.00,1.00,4.00,1,'UNIDAD',62,4.00,0.00,75.95,75.95,1.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,187,'L20261120','2026-12-05'),(90,73,40,'YUCA ROJA',50.00,1.00,50.00,4,'LIBRA',84,0.00,0.00,25.00,25.00,0.00,50.00,NULL,2,'DISPONIBLE PARA LA VENTA',1250.00,0.00,1250.00,190,'L20261123','2026-11-28'),(91,74,27,'FOSFORO',10.00,20.00,200.00,2,'PAQUETE',88,0.00,0.00,200.00,200.00,0.00,200.00,NULL,1,'ALMCEN  PRINCIPAL',2000.00,360.00,2360.00,NULL,NULL,NULL),(92,75,27,'FOSFORO',1.00,20.00,20.00,2,'PAQUETE',88,1.00,0.00,10.00,10.00,0.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(93,76,2,'LECHE RICA LISTA MIL',3.00,1.00,3.00,1,'UNIDAD',62,0.00,0.00,75.95,75.95,4.00,7.00,NULL,1,'ALMCEN  PRINCIPAL',227.85,41.01,268.86,191,'L20261125','2026-12-10'),(94,76,38,'MANZANA ROJA',33.00,1.00,33.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,38.00,71.00,NULL,1,'ALMCEN  PRINCIPAL',1650.00,297.00,1947.00,192,'L20261125','2026-12-09'),(95,77,2,'LECHE RICA LISTA MIL',3.00,1.00,3.00,1,'UNIDAD',62,3.00,0.00,75.95,75.95,0.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',0.00,0.00,0.00,191,'L20261125','2026-12-10'),(96,78,37,'CAFE SANTO DOMINGO DE 1/2 LB',7.00,1.00,7.00,1,'UNIDAD',80,7.00,0.00,200.00,200.00,7.00,14.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(97,78,27,'FOSFORO',38.00,1.00,38.00,1,'UNIDAD',87,38.00,0.00,10.00,10.00,2.00,40.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(98,79,27,'FOSFORO',20.00,1.00,20.00,1,'UNIDAD',87,0.00,0.00,10.00,10.00,122.00,142.00,NULL,1,'ALMCEN  PRINCIPAL',200.00,0.00,200.00,NULL,NULL,NULL),(99,80,27,'FOSFORO',1.00,20.00,20.00,2,'PAQUETE',88,1.00,0.00,200.00,200.00,19.00,39.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(100,81,27,'FOSFORO',2.00,20.00,40.00,2,'PAQUETE',88,0.00,0.00,200.00,200.00,140.00,180.00,NULL,1,'ALMCEN  PRINCIPAL',400.00,72.00,472.00,NULL,NULL,NULL),(101,82,9,'CERVESA PRESIDENTE PQ',48.00,1.00,48.00,1,'UNIDAD',92,0.00,0.00,55.00,55.00,0.00,48.00,NULL,1,'ALMCEN  PRINCIPAL',2640.00,475.20,3115.20,NULL,NULL,NULL),(102,83,9,'CERVESA PRESIDENTE PQ',48.00,1.00,48.00,1,'UNIDAD',92,48.00,0.00,55.00,55.00,0.00,48.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(103,84,9,'CERVESA PRESIDENTE PQ',5.00,1.00,5.00,1,'UNIDAD',92,0.00,0.00,55.00,55.00,7.00,12.00,NULL,1,'ALMCEN  PRINCIPAL',275.00,49.50,324.50,NULL,NULL,NULL),(104,85,9,'CERVESA PRESIDENTE PQ',3.00,1.00,3.00,1,'UNIDAD',92,0.00,0.00,55.00,55.00,12.00,15.00,NULL,1,'ALMCEN  PRINCIPAL',165.00,29.70,194.70,NULL,NULL,NULL),(105,86,9,'CERVESA PRESIDENTE PQ',5.00,12.00,60.00,3,'CAJA',96,0.00,0.00,660.00,660.00,15.00,75.00,NULL,1,'ALMCEN  PRINCIPAL',3300.00,594.00,3894.00,NULL,NULL,NULL),(106,87,27,'FOSFORO',5.00,20.00,100.00,2,'PAQUETE',88,0.00,0.00,200.00,200.00,180.00,280.00,NULL,1,'ALMCEN  PRINCIPAL',1000.00,180.00,1180.00,NULL,NULL,NULL),(107,88,9,'CERVESA PRESIDENTE PQ',2.00,12.00,24.00,3,'CAJA',96,2.00,0.00,660.00,660.00,7.00,31.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(108,89,9,'CERVESA PRESIDENTE PQ',1.00,12.00,12.00,3,'CAJA',96,1.00,0.00,660.00,660.00,7.00,19.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(109,90,9,'CERVESA PRESIDENTE PQ',2.00,12.00,24.00,3,'CAJA',96,0.00,0.00,660.00,660.00,39.00,63.00,NULL,2,'DISPONIBLE PARA LA VENTA',1800.00,274.58,1800.00,NULL,NULL,NULL),(110,91,9,'CERVESA PRESIDENTE PQ',20.00,12.00,240.00,3,'CAJA',96,0.00,0.00,660.00,660.00,62.00,302.00,NULL,1,'ALMCEN  PRINCIPAL',13200.00,2376.00,15576.00,NULL,NULL,NULL),(111,92,9,'CERVESA PRESIDENTE PQ',4.00,12.00,48.00,3,'CAJA',96,4.00,0.00,660.00,660.00,30.00,78.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL,NULL,NULL,NULL,NULL,NULL),(112,93,9,'CERVESA PRESIDENTE PQ',1.00,12.00,12.00,3,'CAJA',96,0.00,0.00,660.00,660.00,250.00,262.00,NULL,2,'DISPONIBLE PARA LA VENTA',900.00,137.29,900.00,NULL,NULL,NULL),(113,94,38,'MANZANA ROJA',1.00,1.00,1.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,64.00,65.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,10.68,70.00,189,'L20261120','2026-12-04'),(114,95,39,'TOMATE BACELO',3.00,1.00,3.00,4,'LIBRA',83,0.00,0.00,25.00,25.00,0.00,3.00,35.00,2,'DISPONIBLE PARA LA VENTA',105.00,0.00,105.00,1,'L20261117','2026-11-23'),(115,96,38,'MANZANA ROJA',2.00,1.00,1.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,31.00,33.00,70.00,1,'ALMCEN  PRINCIPAL',0.00,0.00,0.00,193,'L20261204','2026-12-18'),(116,97,38,'MANZANA ROJA',1.00,1.00,1.00,1,'UNIDAD',82,0.00,0.00,50.00,50.00,66.00,67.00,NULL,1,'ALMCEN  PRINCIPAL',50.00,9.00,59.00,193,'L20261204','2026-12-18');
/*!40000 ALTER TABLE `detalle_entrada_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_factura_de_compra`
--

DROP TABLE IF EXISTS `detalle_factura_de_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_factura_de_compra` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `factura_de_compra` int NOT NULL,
  `articulo` int DEFAULT NULL,
  `descripcion_articulo` varchar(80) DEFAULT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `unidad` int DEFAULT NULL,
  `cantidad` decimal(12,2) DEFAULT NULL,
  `precio_unitario` decimal(12,2) DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `porciento_itbis` decimal(12,2) DEFAULT NULL,
  `porciento_isr` decimal(12,2) DEFAULT NULL,
  `porciento_descuento` decimal(12,2) DEFAULT NULL,
  `total_descuento` decimal(12,2) DEFAULT NULL,
  `total_itbis` decimal(12,2) DEFAULT NULL,
  `total_isr` decimal(12,2) DEFAULT NULL,
  `otros_impuesto` decimal(12,2) DEFAULT NULL,
  `total_impuesto` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `total_a_pagar` decimal(12,2) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_detalle_orden_compra_orden_compra_idx` (`factura_de_compra`) USING BTREE,
  KEY `fk_detalle_orden__articulo_idx` (`articulo`) USING BTREE,
  KEY `fk_detalle_facturcom_arti_empq_idx` (`articulo_empaque`),
  CONSTRAINT `fk_detalle_factura_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_detalle_facturcom_arti_empq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_detalle_orden_compra_factura_compra` FOREIGN KEY (`factura_de_compra`) REFERENCES `factura_de_compra` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=50 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_factura_de_compra`
--

LOCK TABLES `detalle_factura_de_compra` WRITE;
/*!40000 ALTER TABLE `detalle_factura_de_compra` DISABLE KEYS */;
INSERT INTO `detalle_factura_de_compra` VALUES (2,2,39,'tomate bacelo',83,1.00,20.00,4,20.00,25.00,500.00,18.00,0.00,0.00,10.00,90.00,90.00,0.00,NULL,590.00,590.00),(3,3,37,'CAFE SANTO DOMINGO DE 1/2 LB',81,10.00,30.00,3,3.00,2000.00,6000.00,18.00,0.00,0.00,10.00,1080.00,1080.00,0.00,NULL,7080.00,7080.00),(4,4,38,'MANZANA ROJA',82,1.00,3.00,1,3.00,50.00,150.00,18.00,0.00,0.00,10.00,27.00,27.00,0.00,NULL,177.00,177.00),(5,5,38,'MANZANA ROJA',82,1.00,NULL,1,3.00,50.00,150.00,0.00,NULL,0.00,0.00,0.00,NULL,NULL,NULL,150.00,NULL),(38,54,39,'tomate bacelo',83,1.00,20.00,4,20.00,25.00,500.00,18.00,0.00,0.00,10.00,0.00,0.00,0.00,NULL,500.00,500.00),(39,55,40,'YUCA ROJA',84,1.00,50.00,4,50.00,25.00,1250.00,18.00,0.00,0.00,10.00,0.00,0.00,0.00,NULL,1250.00,1250.00),(42,58,27,'FOSFORO',88,20.00,200.00,2,10.00,200.00,2000.00,18.00,0.00,0.00,10.00,360.00,360.00,0.00,NULL,2360.00,2360.00),(43,59,9,'CERVESA PRESIDENTE PQ',92,1.00,48.00,1,48.00,55.00,2640.00,18.00,0.00,0.00,10.00,475.20,475.20,0.00,NULL,3115.20,3115.20),(44,60,9,'CERVESA PRESIDENTE PQ',92,1.00,5.00,1,5.00,55.00,275.00,18.00,0.00,0.00,10.00,49.50,49.50,0.00,NULL,324.50,324.50),(45,61,9,'CERVESA PRESIDENTE PQ',92,1.00,3.00,1,3.00,55.00,165.00,18.00,0.00,0.00,10.00,29.70,29.70,0.00,NULL,194.70,194.70),(46,62,9,'CERVESA PRESIDENTE PQ',96,12.00,60.00,3,5.00,660.00,3300.00,18.00,0.00,0.00,10.00,594.00,594.00,0.00,NULL,3894.00,3894.00),(47,63,27,'FOSFORO',88,20.00,100.00,2,5.00,200.00,1000.00,18.00,0.00,0.00,10.00,180.00,180.00,0.00,NULL,1180.00,1180.00),(49,65,9,'CERVESA PRESIDENTE PQ',96,12.00,240.00,3,20.00,660.00,13200.00,18.00,0.00,0.00,10.00,2376.00,2376.00,0.00,NULL,15576.00,15576.00);
/*!40000 ALTER TABLE `detalle_factura_de_compra` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_factura_de_venta`
--

DROP TABLE IF EXISTS `detalle_factura_de_venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_factura_de_venta` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `factura` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(250) CHARACTER SET latin1 COLLATE latin1_swedish_ci NOT NULL,
  `unidad` int DEFAULT NULL,
  `nombre_unidad` varchar(10) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `precio_compra` decimal(12,2) DEFAULT NULL,
  `existencia_actual` decimal(12,2) DEFAULT NULL,
  `nueva_existencia` decimal(12,2) DEFAULT NULL,
  `almacen` int DEFAULT NULL,
  `nombre_almacen` varchar(50) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `precio_venta` decimal(12,2) DEFAULT NULL,
  `cantidad` decimal(12,2) NOT NULL,
  `sub_total` decimal(12,2) NOT NULL,
  `total_descuento` decimal(12,2) NOT NULL,
  `total_itbis` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `porciento_descuento` decimal(12,2) NOT NULL,
  `porciento_itbis` decimal(12,2) NOT NULL,
  `numero_de_linea` int NOT NULL,
  `cantidad_devuelta` decimal(12,2) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `detalle_entrada_inventario_ibfk_5` (`almacen`) USING BTREE,
  KEY `fk_det_entrada_inv_articulo` (`articulo`) USING BTREE,
  KEY `fk_det_entrada_inv_entrada_inv` (`factura`) USING BTREE,
  KEY `fk_det_entrada_inv_unidad` (`unidad`) USING BTREE,
  KEY `fk_det_fact_art_empa_idx` (`articulo_empaque`),
  CONSTRAINT `fk_det_ent_inv_articulo_copy` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_det_ent_inv_unidad_copy` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_det_fact_art_empaq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_det_fact_factura` FOREIGN KEY (`factura`) REFERENCES `factura_de_venta` (`codigo`),
  CONSTRAINT `fk_ent_det_inv_almacen_copy` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=135 DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_factura_de_venta`
--

LOCK TABLES `detalle_factura_de_venta` WRITE;
/*!40000 ALTER TABLE `detalle_factura_de_venta` DISABLE KEYS */;
INSERT INTO `detalle_factura_de_venta` VALUES (1,1,39,'tomate bacelo',4,'LIBRA',83,1.00,2.00,25.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,2.00,70.00,0.00,12.60,82.60,0.00,18.00,1,0.00),(2,2,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,12.60,82.60,0.00,18.00,1,0.00),(3,3,37,'CAFE SANTO DOMINGO DE 1/2 LB PAQUETE',1,'UNIDAD',80,1.00,1.00,200.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',250.00,1.00,250.00,0.00,45.00,295.00,0.00,18.00,1,0.00),(4,4,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,18.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,5.34,35.00,0.00,18.00,1,0.00),(5,4,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,2,0.00),(6,5,39,'tomate bacelo',4,'LIBRA',83,1.00,3.00,25.00,17.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,3.00,105.00,0.00,0.00,105.00,0.00,0.00,1,3.00),(7,6,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,14.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(8,7,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,13.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(9,8,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,11.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(10,9,37,'CAFE SANTO DOMINGO DE 1/2 LB PAQUETE',1,'UNIDAD',80,1.00,1.00,200.00,29.00,NULL,2,'DISPONIBLE PARA LA VENTA',250.00,1.00,250.00,0.00,38.14,250.00,0.00,18.00,1,0.00),(11,9,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,2,0.00),(12,10,39,'tomate bacelo',4,'LIBRA',83,1.00,10.00,25.00,12.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,10.00,350.00,0.00,0.00,350.00,0.00,0.00,1,0.00),(13,11,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(14,11,37,'CAFE SANTO DOMINGO DE 1/2 LB PAQUETE',1,'UNIDAD',80,1.00,1.00,200.00,28.00,NULL,2,'DISPONIBLE PARA LA VENTA',250.00,1.00,250.00,0.00,38.14,250.00,0.00,18.00,2,0.00),(24,21,39,'tomate bacelo',4,'LIBRA',83,1.00,2.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,2.00,70.00,0.00,0.00,70.00,0.00,0.00,1,0.00),(25,22,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(37,27,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,4.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(38,28,39,'tomate bacelo',4,'LIBRA',83,1.00,3.00,25.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,3.00,105.00,0.00,0.00,105.00,0.00,0.00,1,0.00),(39,29,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(42,32,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(43,33,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(44,34,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(45,35,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(46,36,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,7.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(48,38,39,'tomate bacelo',4,'LIBRA',83,1.00,3.00,25.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,3.00,105.00,0.00,0.00,105.00,0.00,0.00,1,0.00),(49,39,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,2.00,50.00,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,2.00,140.00,0.00,21.36,140.00,0.00,18.00,1,0.00),(50,40,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,17.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(51,41,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,6.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(52,42,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(54,44,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,6.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(57,47,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,16.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(58,48,39,'tomate bacelo',4,'LIBRA',83,1.00,2.00,25.00,16.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,2.00,70.00,0.00,0.00,70.00,0.00,0.00,1,0.00),(59,49,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,13.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(60,50,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,13.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(61,51,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,11.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(62,52,37,'CAFE SANTO DOMINGO DE 1/2 LB PAQUETE',1,'UNIDAD',80,1.00,1.00,200.00,28.00,NULL,2,'DISPONIBLE PARA LA VENTA',250.00,1.00,250.00,0.00,38.14,250.00,0.00,18.00,1,0.00),(63,53,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(64,54,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(65,55,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(66,56,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(67,57,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,6.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(68,58,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(69,59,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(70,60,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(71,61,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(72,62,39,'tomate bacelo',4,'LIBRA',83,1.00,1.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(73,63,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,4.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(76,66,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(77,67,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,2.00,50.00,52.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,2.00,140.00,0.00,21.36,140.00,0.00,18.00,1,0.00),(80,70,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,2.00,50.00,50.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,2.00,140.00,0.00,21.36,140.00,0.00,18.00,1,0.00),(81,71,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,48.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(82,72,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,47.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(83,73,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,46.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(84,74,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,45.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(85,75,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,45.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(86,76,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,43.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(87,77,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,2.00,50.00,43.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,2.00,140.00,0.00,21.36,140.00,0.00,18.00,1,0.00),(89,79,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(90,80,40,'YUCA ROJA',4,'LIBRA',84,1.00,3.00,25.00,50.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,3.00,105.00,0.00,0.00,105.00,0.00,0.00,1,0.00),(94,84,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,4.00,10.00,200.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,4.00,60.00,0.00,9.15,60.00,0.00,18.00,1,0.00),(95,85,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,2.00,10.00,196.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,2.00,30.00,0.00,4.58,30.00,0.00,18.00,1,0.00),(96,86,40,'YUCA ROJA',4,'LIBRA',84,1.00,2.00,25.00,47.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,2.00,70.00,0.00,0.00,70.00,0.00,0.00,1,0.00),(97,87,40,'YUCA ROJA',4,'LIBRA',84,1.00,1.00,25.00,47.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(98,88,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,1.00,10.00,194.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,1.00,15.00,0.00,2.29,15.00,0.00,18.00,1,0.00),(99,89,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,40.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(100,90,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,10.00,10.00,193.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,10.00,150.00,0.00,22.88,150.00,0.00,18.00,1,0.00),(101,91,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,1.00,10.00,193.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,1.00,15.00,0.00,2.29,15.00,0.00,18.00,1,0.00),(102,92,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,40.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(103,93,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,4.00,75.95,7.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,4.00,280.00,0.00,42.71,280.00,0.00,18.00,1,0.00),(104,94,37,'CAFE SANTO DOMINGO DE 1/2 LB PAQUETE',1,'UNIDAD',80,1.00,4.00,200.00,14.00,NULL,2,'DISPONIBLE PARA LA VENTA',250.00,4.00,1000.00,0.00,152.54,1000.00,0.00,18.00,1,0.00),(105,95,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,20.00,10.00,182.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,20.00,300.00,0.00,45.76,300.00,0.00,18.00,1,0.00),(108,97,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,12.00,55.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,12.00,900.00,0.00,137.29,900.00,0.00,18.00,1,0.00),(109,98,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,12.00,55.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,12.00,900.00,0.00,137.29,900.00,0.00,18.00,1,0.00),(110,98,45,'DEPÃ“SITO CASCO DE CERVEZA (CAJA DE 12)',1,'UNIDAD',93,1.00,1.00,0.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',300.00,1.00,300.00,0.00,0.00,300.00,0.00,0.00,2,0.00),(111,99,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,12.00,55.00,24.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,12.00,900.00,0.00,137.29,900.00,0.00,18.00,1,0.00),(112,99,45,'DEPÃ“SITO CASCO DE CERVEZA',1,'UNIDAD',93,1.00,1.00,0.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',300.00,1.00,300.00,0.00,0.00,300.00,0.00,0.00,2,0.00),(113,100,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,5.00,55.00,24.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,5.00,375.00,0.00,57.20,375.00,0.00,18.00,1,0.00),(114,101,9,'CERVESA PRESIDENTE PQ caja',3,'CAJA',96,12.00,24.00,660.00,75.00,NULL,2,'DISPONIBLE PARA LA VENTA',900.00,2.00,1800.00,0.00,274.58,1800.00,0.00,18.00,1,0.00),(115,102,9,'CERVESA PRESIDENTE PQ caja',3,'CAJA',96,12.00,12.00,660.00,75.00,NULL,2,'DISPONIBLE PARA LA VENTA',900.00,1.00,900.00,0.00,137.29,900.00,0.00,18.00,1,0.00),(116,103,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,1.00,55.00,39.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,1.00,75.00,0.00,11.44,75.00,0.00,18.00,1,0.00),(117,104,9,'CERVESA PRESIDENTE PQ caja',3,'CAJA',96,12.00,24.00,660.00,62.00,NULL,2,'DISPONIBLE PARA LA VENTA',900.00,2.00,1800.00,0.00,274.58,1800.00,0.00,18.00,1,0.00),(118,105,9,'CERVESA PRESIDENTE PQ caja',3,'CAJA',96,12.00,12.00,660.00,62.00,NULL,2,'DISPONIBLE PARA LA VENTA',900.00,1.00,900.00,0.00,137.29,900.00,0.00,18.00,1,0.00),(119,105,45,'DEPÃ“SITO CASCO DE CERVEZA',1,'UNIDAD',93,1.00,1.00,0.00,0.00,NULL,2,'DISPONIBLE PARA LA VENTA',300.00,1.00,300.00,0.00,0.00,300.00,0.00,0.00,2,0.00),(120,106,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,66.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(121,106,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,1.00,10.00,280.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,1.00,15.00,0.00,2.29,15.00,0.00,18.00,2,0.00),(122,107,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,1.00,55.00,266.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,1.00,75.00,0.00,11.44,75.00,0.00,18.00,1,0.00),(123,108,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',92,1.00,15.00,55.00,265.00,NULL,2,'DISPONIBLE PARA LA VENTA',75.00,15.00,1125.00,0.00,171.61,1125.00,0.00,18.00,1,0.00),(124,109,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,2.00,10.00,279.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,2.00,30.00,0.00,4.58,30.00,0.00,18.00,1,0.00),(129,114,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,65.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(130,115,27,'FOSFORO CAJITA',1,'UNIDAD',87,1.00,13.00,10.00,277.00,NULL,2,'DISPONIBLE PARA LA VENTA',15.00,13.00,195.00,0.00,29.75,195.00,0.00,18.00,1,0.00),(131,116,2,'LECHE RICA LISTA MIL CAJITA DE 1L',1,'UNIDAD',62,1.00,1.00,75.95,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,1,0.00),(132,117,39,'TOMATE BACELO',4,'LIBRA',83,1.00,1.00,25.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(133,118,39,'TOMATE BACELO',4,'LIBRA',83,1.00,1.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',35.00,1.00,35.00,0.00,0.00,35.00,0.00,0.00,1,0.00),(134,118,38,'MANZANA ROJA',1,'UNIDAD',82,1.00,1.00,50.00,67.00,NULL,2,'DISPONIBLE PARA LA VENTA',70.00,1.00,70.00,0.00,10.68,70.00,0.00,18.00,2,0.00);
/*!40000 ALTER TABLE `detalle_factura_de_venta` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_factura_venta_lote`
--

DROP TABLE IF EXISTS `detalle_factura_venta_lote`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_factura_venta_lote` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `detalle_factura_de_venta` int NOT NULL,
  `lote` int NOT NULL,
  `almacen` int NOT NULL,
  `cantidad` decimal(12,2) NOT NULL COMMENT 'unidad base',
  `cantidad_devuelta` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT 'unidad base ya repuesta por devoluciÃ³n/anulaciÃ³n',
  `lote_vencido` bit(1) NOT NULL DEFAULT b'0' COMMENT 'se vendiÃ³ con el lote vencido',
  `autorizado_por` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'supervisor que autorizÃ³ vender el lote vencido',
  `fecha` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`codigo`),
  KEY `idx_dfvl_detalle` (`detalle_factura_de_venta`),
  KEY `idx_dfvl_lote` (`lote`),
  KEY `fk_dfvl_almacen` (`almacen`),
  CONSTRAINT `fk_dfvl_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_dfvl_detalle` FOREIGN KEY (`detalle_factura_de_venta`) REFERENCES `detalle_factura_de_venta` (`codigo`),
  CONSTRAINT `fk_dfvl_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=68 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_factura_venta_lote`
--

LOCK TABLES `detalle_factura_venta_lote` WRITE;
/*!40000 ALTER TABLE `detalle_factura_venta_lote` DISABLE KEYS */;
INSERT INTO `detalle_factura_venta_lote` VALUES (1,1,1,2,2.00,0.00,_binary '\0',NULL,'2026-11-17 10:11:16'),(2,2,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-17 10:16:22'),(3,4,1,2,1.00,0.00,_binary '\0',NULL,'2026-11-17 11:43:07'),(4,5,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-17 11:43:07'),(5,6,1,2,3.00,3.00,_binary '\0',NULL,'2026-11-17 14:32:12'),(6,7,1,2,1.00,0.00,_binary '\0',NULL,'2026-11-17 17:53:19'),(7,8,1,2,1.00,0.00,_binary '\0',NULL,'2026-11-18 15:12:34'),(8,9,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-18 15:19:40'),(9,11,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-19 14:39:50'),(10,12,1,2,10.00,0.00,_binary '\0',NULL,'2026-11-19 14:40:39'),(11,13,1,2,1.00,1.00,_binary '\0',NULL,'2026-11-19 15:06:35'),(12,24,1,2,2.00,0.00,_binary '\0',NULL,'2026-11-19 16:58:13'),(13,25,186,2,1.00,0.00,_binary '\0',NULL,'2026-11-19 17:05:30'),(15,37,186,2,1.00,0.00,_binary '\0',NULL,'2026-11-19 17:21:04'),(16,38,186,2,3.00,0.00,_binary '\0',NULL,'2026-11-19 17:25:48'),(17,39,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-19 17:47:36'),(18,42,187,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 08:18:52'),(19,43,187,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 08:39:08'),(20,44,187,2,1.00,1.00,_binary '\0',NULL,'2026-11-20 08:39:43'),(21,45,187,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 08:47:52'),(22,46,187,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 10:21:07'),(23,48,188,2,3.00,0.00,_binary '\0',NULL,'2026-11-20 10:35:54'),(24,49,2,2,2.00,0.00,_binary '\0',NULL,'2026-11-20 10:36:22'),(25,50,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 10:53:10'),(26,51,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 11:02:01'),(27,52,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 14:03:33'),(28,54,187,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 14:16:04'),(29,57,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 14:23:24'),(30,58,188,2,2.00,0.00,_binary '\0',NULL,'2026-11-20 14:24:34'),(31,59,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 14:28:49'),(32,60,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 14:29:44'),(33,61,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 14:55:23'),(34,63,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:44:22'),(35,64,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:45:10'),(36,65,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:45:31'),(37,66,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:45:55'),(38,67,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:47:00'),(39,68,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:54:46'),(40,69,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:55:18'),(41,70,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:56:08'),(42,71,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:58:36'),(43,72,188,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 15:59:27'),(44,73,2,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 16:08:25'),(45,76,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-20 16:45:19'),(46,77,189,2,2.00,0.00,_binary '\0',NULL,'2026-11-20 16:50:21'),(47,80,189,2,2.00,0.00,_binary '\0',NULL,'2026-11-23 10:08:22'),(48,81,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 10:25:52'),(49,82,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 11:36:17'),(50,83,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 13:17:25'),(51,84,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 13:27:50'),(52,85,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 13:28:21'),(53,86,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 13:40:14'),(54,87,189,2,2.00,0.00,_binary '\0',NULL,'2026-11-23 13:40:49'),(55,89,187,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 14:55:23'),(56,90,190,2,3.00,0.00,_binary '\0',NULL,'2026-11-23 16:36:25'),(57,96,190,2,2.00,0.00,_binary '\0',NULL,'2026-11-23 17:36:36'),(58,97,190,2,1.00,0.00,_binary '\0',NULL,'2026-11-23 17:37:24'),(59,99,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-24 14:01:48'),(60,102,189,2,1.00,0.00,_binary '\0',NULL,'2026-11-24 14:05:21'),(61,103,187,2,4.00,0.00,_binary '\0',NULL,'2026-11-25 12:44:19'),(62,120,189,2,1.00,0.00,_binary '\0',NULL,'2026-12-03 14:40:57'),(63,129,189,2,1.00,1.00,_binary '\0',NULL,'2026-12-04 08:51:04'),(64,131,191,2,1.00,0.00,_binary '\0',NULL,'2026-12-04 14:06:37'),(65,132,1,2,1.00,0.00,_binary '','NINO ALMONTE','2026-12-04 14:50:10'),(66,133,1,2,1.00,0.00,_binary '','NINO ALMONTE','2026-12-04 16:28:13'),(67,134,189,2,1.00,0.00,_binary '\0',NULL,'2026-12-04 16:28:13');
/*!40000 ALTER TABLE `detalle_factura_venta_lote` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_liquidacion_delivery`
--

DROP TABLE IF EXISTS `detalle_liquidacion_delivery`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_liquidacion_delivery` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `liquidacion_delivery` int NOT NULL,
  `factura` int NOT NULL,
  `tipo_pago` varchar(10) NOT NULL,
  `monto` decimal(18,2) NOT NULL,
  `cliente` int DEFAULT NULL,
  `anulada` tinyint(1) NOT NULL DEFAULT '0',
  `factura_activa` int GENERATED ALWAYS AS (if((`anulada` = 0),`factura`,NULL)) STORED,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_detalle_liq_factura_activa` (`factura_activa`),
  KEY `idx_detalle_liq_liquidacion` (`liquidacion_delivery`),
  KEY `fk_detalle_liq_cliente_liq_idx` (`codigo`,`cliente`),
  KEY `fk_detalle_liq_liquidacion_cliente_idx` (`cliente`),
  KEY `idx_detalle_liq_factura` (`factura`),
  CONSTRAINT `fk_detalle_liq_factura` FOREIGN KEY (`factura`) REFERENCES `factura_de_venta` (`codigo`),
  CONSTRAINT `fk_detalle_liq_liquidacion` FOREIGN KEY (`liquidacion_delivery`) REFERENCES `liquidacion_delivery` (`codigo`),
  CONSTRAINT `fk_detalle_liq_liquidacion_cliente` FOREIGN KEY (`cliente`) REFERENCES `cliente` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_liquidacion_delivery`
--

LOCK TABLES `detalle_liquidacion_delivery` WRITE;
/*!40000 ALTER TABLE `detalle_liquidacion_delivery` DISABLE KEYS */;
INSERT INTO `detalle_liquidacion_delivery` (`codigo`, `liquidacion_delivery`, `factura`, `tipo_pago`, `monto`, `cliente`, `anulada`) VALUES (1,1,1,'CONTADO',70.00,NULL,0),(2,2,8,'CONTADO',70.00,NULL,0),(3,3,10,'FIADO',350.00,NULL,0),(4,4,32,'FIADO',70.00,14,0),(5,5,42,'CONTADO',70.00,NULL,0),(6,5,44,'CONTADO',70.00,NULL,0),(7,5,47,'CONTADO',35.00,NULL,0),(8,5,49,'CONTADO',35.00,NULL,0),(9,5,50,'CONTADO',35.00,NULL,0),(10,5,53,'CONTADO',35.00,NULL,0),(11,5,55,'CONTADO',35.00,NULL,0),(12,5,57,'CONTADO',35.00,NULL,0),(13,5,58,'CONTADO',35.00,NULL,0),(14,6,40,'CONTADO',35.00,NULL,0),(15,7,72,'CONTADO',70.00,NULL,0),(16,7,73,'CONTADO',70.00,NULL,0),(17,7,77,'CONTADO',140.00,NULL,0),(18,7,79,'FIADO',70.00,NULL,0),(19,7,85,'CONTADO',30.00,NULL,0),(20,7,90,'CONTADO',150.00,NULL,0),(21,7,104,'CONTADO',1800.00,NULL,0),(22,7,105,'CONTADO',1200.00,NULL,0),(23,8,51,'CONTADO',35.00,NULL,0),(24,8,54,'CONTADO',35.00,NULL,0),(25,8,60,'FIADO',35.00,NULL,0),(26,8,63,'CONTADO',70.00,NULL,0),(27,8,71,'FIADO',70.00,NULL,0),(28,8,80,'CONTADO',105.00,NULL,0),(29,8,92,'FIADO',70.00,NULL,0),(30,8,106,'CONTADO',85.00,NULL,0);
/*!40000 ALTER TABLE `detalle_liquidacion_delivery` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_merma`
--

DROP TABLE IF EXISTS `detalle_merma`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_merma` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `merma` int NOT NULL,
  `articulo` int NOT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `descripcion_articulo` varchar(255) DEFAULT NULL,
  `cantidad` decimal(18,4) NOT NULL,
  `factor_conversion` decimal(18,4) NOT NULL DEFAULT '1.0000',
  `nombre_unidad` varchar(100) DEFAULT NULL,
  `costo_unitario` decimal(18,4) NOT NULL DEFAULT '0.0000',
  `total` decimal(18,2) NOT NULL DEFAULT '0.00',
  `lote` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_detalle_merma_merma` (`merma`),
  KEY `fk_detalle_merma_articulo` (`articulo`),
  KEY `fk_detalle_merma_articulo_empaque` (`articulo_empaque`),
  KEY `idx_det_mer_lote` (`lote`),
  CONSTRAINT `fk_det_mer_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_detalle_merma_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_detalle_merma_articulo_empaque` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_detalle_merma_merma` FOREIGN KEY (`merma`) REFERENCES `merma` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_merma`
--

LOCK TABLES `detalle_merma` WRITE;
/*!40000 ALTER TABLE `detalle_merma` DISABLE KEYS */;
INSERT INTO `detalle_merma` VALUES (1,1,27,88,'FOSFORO',1.0000,20.0000,'PAQUETE',200.0000,200.00,NULL),(2,2,38,82,'MANZANA ROJA',5.0000,1.0000,'UNIDAD',50.0000,250.00,192),(3,3,27,87,'FOSFORO',1.0000,1.0000,'UNIDAD',10.0000,10.00,NULL);
/*!40000 ALTER TABLE `detalle_merma` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_ordende_de_compra`
--

DROP TABLE IF EXISTS `detalle_ordende_de_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_ordende_de_compra` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `orden_de_compra` int NOT NULL,
  `articulo` int DEFAULT NULL,
  `descripcion_articulo` varchar(80) DEFAULT NULL,
  `unidad` int DEFAULT NULL,
  `precio_unitario` decimal(12,2) DEFAULT NULL,
  `cantidad` decimal(12,2) DEFAULT NULL,
  `cantidad_recibida` decimal(12,2) DEFAULT NULL,
  `impuesto` decimal(12,2) DEFAULT NULL,
  `descuento` decimal(12,2) DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `pendiente` decimal(12,2) DEFAULT NULL,
  `otros_impuesto` decimal(12,2) DEFAULT NULL,
  `itbis` decimal(12,2) DEFAULT NULL,
  `isr` decimal(12,2) DEFAULT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_detalle_orden_compra_orden_compra_idx` (`orden_de_compra`) USING BTREE,
  KEY `fk_detalle_orden__articulo_idx` (`articulo`) USING BTREE,
  KEY `fk_detalle_orden_art_empq_idx` (`articulo_empaque`),
  KEY `fk_detalle_orden_unidad_idx` (`unidad`),
  CONSTRAINT `fk_detalle_orden_art_empq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_detalle_orden_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_detalle_orden_compra_orden_compra` FOREIGN KEY (`orden_de_compra`) REFERENCES `orden_de_compra` (`codigo`),
  CONSTRAINT `fk_detalle_orden_unidad` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_ordende_de_compra`
--

LOCK TABLES `detalle_ordende_de_compra` WRITE;
/*!40000 ALTER TABLE `detalle_ordende_de_compra` DISABLE KEYS */;
/*!40000 ALTER TABLE `detalle_ordende_de_compra` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_recepcion_mercancia`
--

DROP TABLE IF EXISTS `detalle_recepcion_mercancia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_recepcion_mercancia` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `recepcion_mercancia` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(255) NOT NULL,
  `nombre_unidad` varchar(20) NOT NULL DEFAULT 'UNIDAD',
  `unidad` int NOT NULL,
  `cantidad_recibida` decimal(12,2) NOT NULL,
  `precio_unitario` decimal(12,2) NOT NULL,
  `sub_total` decimal(12,2) NOT NULL,
  `itbis` decimal(12,2) NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `almacen` int DEFAULT NULL,
  `lote` int DEFAULT NULL,
  `numero_lote` varchar(50) DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_det_rec_articulo` (`articulo`),
  KEY `fk_det_recepcion_mercancia_idx` (`codigo`,`recepcion_mercancia`),
  KEY `fk_det_recepcion_unidad_idx` (`unidad`),
  KEY `fk_det_recepcion_recepcion_idx` (`recepcion_mercancia`),
  KEY `fk_det_recepcion_art_empaque_idx` (`articulo_empaque`),
  KEY `fk_det_recepcion_alm_idx` (`almacen`),
  KEY `idx_det_rec_lote` (`lote`),
  CONSTRAINT `fk_det_rec_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_det_recepcion_alm` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_det_recepcion_art_empaque` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_det_recepcion_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_det_recepcion_recepcion` FOREIGN KEY (`recepcion_mercancia`) REFERENCES `recepcion_mercancia` (`codigo`),
  CONSTRAINT `fk_det_recepcion_unidad` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=49 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_recepcion_mercancia`
--

LOCK TABLES `detalle_recepcion_mercancia` WRITE;
/*!40000 ALTER TABLE `detalle_recepcion_mercancia` DISABLE KEYS */;
INSERT INTO `detalle_recepcion_mercancia` VALUES (2,2,39,'tomate bacelo','LIBRA',4,20.00,25.00,500.00,90.00,590.00,83,1.00,20.00,1,1,'L20261117','2026-11-23'),(3,3,37,'CAFE SANTO DOMINGO DE 1/2 LB','CAJA',3,3.00,2000.00,6000.00,1080.00,7080.00,81,10.00,30.00,1,NULL,NULL,NULL),(4,4,38,'MANZANA ROJA','UNIDAD',1,3.00,50.00,150.00,27.00,177.00,82,1.00,3.00,1,2,'L20261117','2026-12-01'),(37,21,39,'tomate bacelo','LIBRA',4,20.00,25.00,500.00,0.00,500.00,83,1.00,20.00,2,188,'L20261120','2026-11-26'),(38,22,40,'YUCA ROJA','LIBRA',4,50.00,25.00,1250.00,0.00,1250.00,84,1.00,50.00,2,190,'L20261123','2026-11-28'),(41,25,27,'FOSFORO','PAQUETE',2,10.00,200.00,2000.00,360.00,2360.00,88,20.00,200.00,1,NULL,NULL,NULL),(42,26,9,'CERVESA PRESIDENTE PQ','UNIDAD',1,48.00,55.00,2640.00,475.20,3115.20,92,1.00,48.00,1,NULL,NULL,NULL),(43,27,9,'CERVESA PRESIDENTE PQ','UNIDAD',1,5.00,55.00,275.00,49.50,324.50,92,1.00,5.00,1,NULL,NULL,NULL),(44,28,9,'CERVESA PRESIDENTE PQ','UNIDAD',1,3.00,55.00,165.00,29.70,194.70,92,1.00,3.00,1,NULL,NULL,NULL),(45,29,9,'CERVESA PRESIDENTE PQ','CAJA',3,5.00,660.00,3300.00,594.00,3894.00,96,12.00,60.00,1,NULL,NULL,NULL),(46,30,27,'FOSFORO','PAQUETE',2,5.00,200.00,1000.00,180.00,1180.00,88,20.00,100.00,1,NULL,NULL,NULL),(48,32,9,'CERVESA PRESIDENTE PQ','CAJA',3,20.00,660.00,13200.00,2376.00,15576.00,96,12.00,240.00,1,NULL,NULL,NULL);
/*!40000 ALTER TABLE `detalle_recepcion_mercancia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_recibo_de_egreso`
--

DROP TABLE IF EXISTS `detalle_recibo_de_egreso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_recibo_de_egreso` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `recibo_egreso` int DEFAULT NULL,
  `factura` int DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_antes` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_despues` decimal(12,2) DEFAULT NULL,
  `concepto` varchar(250) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_recibo_egreso` (`recibo_egreso`) USING BTREE,
  KEY `fk_factura5` (`factura`) USING BTREE,
  KEY `FK3BFADB205E043917` (`recibo_egreso`) USING BTREE,
  KEY `FK3BFADB2032CF67C4` (`factura`) USING BTREE,
  CONSTRAINT `detalle_recibo_egreso_ibfk_1` FOREIGN KEY (`factura`) REFERENCES `factura_de_compra` (`codigo`),
  CONSTRAINT `detalle_recibo_egreso_ibfk_2` FOREIGN KEY (`recibo_egreso`) REFERENCES `recibo_de_egreso` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_recibo_de_egreso`
--

LOCK TABLES `detalle_recibo_de_egreso` WRITE;
/*!40000 ALTER TABLE `detalle_recibo_de_egreso` DISABLE KEYS */;
INSERT INTO `detalle_recibo_de_egreso` VALUES (1,1,2,590.00,590.00,0.00,NULL),(2,2,3,7080.00,7080.00,0.00,NULL),(3,3,4,177.00,177.00,0.00,NULL),(44,44,54,500.00,500.00,0.00,NULL),(45,45,55,1250.00,1250.00,0.00,NULL),(46,46,58,2360.00,2360.00,0.00,NULL),(47,47,59,3115.20,3115.20,0.00,NULL),(48,48,60,324.50,324.50,0.00,NULL),(49,49,61,194.70,194.70,0.00,NULL),(50,50,62,3894.00,3894.00,0.00,NULL),(51,51,63,1180.00,1180.00,0.00,NULL),(52,52,65,15576.00,15576.00,0.00,NULL),(53,53,5,150.00,150.00,0.00,'Pago a factura total en este recibo ');
/*!40000 ALTER TABLE `detalle_recibo_de_egreso` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_recibo_de_ingreso`
--

DROP TABLE IF EXISTS `detalle_recibo_de_ingreso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_recibo_de_ingreso` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `recibo_ingreso` int DEFAULT NULL,
  `factura` int DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_antes` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_despues` decimal(12,2) DEFAULT NULL,
  `concepto` varchar(250) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_recibo_ingreso` (`recibo_ingreso`) USING BTREE,
  KEY `fk_factura5` (`factura`) USING BTREE,
  KEY `FK3BFADB205E043917` (`recibo_ingreso`) USING BTREE,
  KEY `FK3BFADB2032CF67C4` (`factura`) USING BTREE,
  CONSTRAINT `detalle_recibo_ingreso_ibfk_1` FOREIGN KEY (`factura`) REFERENCES `factura_de_venta` (`codigo`),
  CONSTRAINT `detalle_recibo_ingreso_ibfk_2` FOREIGN KEY (`recibo_ingreso`) REFERENCES `recibo_de_ingreso` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=63 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_recibo_de_ingreso`
--

LOCK TABLES `detalle_recibo_de_ingreso` WRITE;
/*!40000 ALTER TABLE `detalle_recibo_de_ingreso` DISABLE KEYS */;
INSERT INTO `detalle_recibo_de_ingreso` VALUES (1,1,2,70.00,70.00,0.00,'PAgo Factura de venta #2'),(2,2,1,70.00,70.00,0.00,'Pago total a factura en este recibo '),(3,3,3,250.00,250.00,0.00,'Pago total a factura en este recibo '),(4,4,6,35.00,35.00,0.00,'PAgo Factura de venta #6'),(5,5,7,35.00,35.00,0.00,'PAgo Factura de venta #7'),(6,6,8,70.00,70.00,0.00,'Pago total a factura en este recibo '),(7,7,9,320.00,320.00,0.00,'PAgo Factura de venta #9'),(8,8,11,285.00,285.00,0.00,'PAgo Factura de venta #11'),(9,9,21,70.00,70.00,0.00,'PAgo Factura de venta #21'),(10,10,27,35.00,35.00,0.00,'PAgo Factura de venta #27'),(11,11,29,70.00,70.00,0.00,'PAgo Factura de venta #29'),(12,12,33,70.00,70.00,0.00,'PAgo Factura de venta #33'),(13,13,34,70.00,70.00,0.00,'PAgo Factura de venta #34'),(14,14,36,70.00,70.00,0.00,'PAgo Factura de venta #36'),(15,15,41,70.00,70.00,0.00,'PAgo Factura de venta #41'),(16,16,61,35.00,35.00,0.00,'PAgo Factura de venta #61'),(17,17,66,70.00,70.00,0.00,'PAgo Factura de venta #66'),(18,18,70,140.00,140.00,0.00,'PAgo Factura de venta #70'),(19,19,42,70.00,70.00,0.00,'Pago total a factura en este recibo '),(20,20,44,70.00,70.00,0.00,'Pago total a factura en este recibo '),(21,21,47,35.00,35.00,0.00,'Pago total a factura en este recibo '),(22,22,49,35.00,35.00,0.00,'Pago total a factura en este recibo '),(23,23,50,35.00,35.00,0.00,'Pago total a factura en este recibo '),(24,24,53,35.00,35.00,0.00,'Pago total a factura en este recibo '),(25,25,55,35.00,35.00,0.00,'Pago total a factura en este recibo '),(26,26,57,35.00,35.00,0.00,'Pago total a factura en este recibo '),(27,27,58,35.00,35.00,0.00,'Pago total a factura en este recibo '),(28,28,40,35.00,35.00,0.00,'Pago total a factura en este recibo '),(29,29,74,70.00,70.00,0.00,'PAgo Factura de venta #74'),(30,30,75,70.00,70.00,0.00,'PAgo Factura de venta #75'),(31,31,76,70.00,70.00,0.00,'PAgo Factura de venta #76'),(32,32,84,60.00,60.00,0.00,'PAgo Factura de venta #84'),(33,33,86,70.00,70.00,0.00,'PAgo Factura de venta #86'),(34,34,87,35.00,35.00,0.00,'PAgo Factura de venta #87'),(35,35,88,15.00,15.00,0.00,'PAgo Factura de venta #88'),(36,36,89,70.00,70.00,0.00,'PAgo Factura de venta #89'),(37,37,93,280.00,280.00,0.00,'PAgo Factura de venta #93'),(38,38,94,1000.00,1000.00,0.00,'PAgo Factura de venta #94'),(39,39,95,300.00,300.00,0.00,'PAgo Factura de venta #95'),(40,40,97,900.00,900.00,0.00,'PAgo Factura de venta #97'),(41,41,98,1200.00,1200.00,0.00,'PAgo Factura de venta #98'),(42,42,99,1200.00,1200.00,0.00,'PAgo Factura de venta #99'),(43,43,100,375.00,375.00,0.00,'PAgo Factura de venta #100'),(44,44,103,75.00,75.00,0.00,'PAgo Factura de venta #103'),(45,45,72,70.00,70.00,0.00,'Pago total a factura en este recibo '),(46,46,73,70.00,70.00,0.00,'Pago total a factura en este recibo '),(47,47,77,140.00,140.00,0.00,'Pago total a factura en este recibo '),(48,48,85,30.00,30.00,0.00,'Pago total a factura en este recibo '),(49,49,90,150.00,150.00,0.00,'Pago total a factura en este recibo '),(50,50,104,1800.00,1800.00,0.00,'Pago total a factura en este recibo '),(51,51,105,1200.00,1200.00,0.00,'Pago total a factura en este recibo '),(52,52,51,35.00,35.00,0.00,'Pago total a factura en este recibo '),(53,53,54,35.00,35.00,0.00,'Pago total a factura en este recibo '),(54,54,63,70.00,70.00,0.00,'Pago total a factura en este recibo '),(55,55,80,105.00,105.00,0.00,'Pago total a factura en este recibo '),(56,56,106,85.00,85.00,0.00,'Pago total a factura en este recibo '),(57,57,107,75.00,75.00,0.00,'PAgo Factura de venta #107'),(58,58,108,1125.00,1125.00,0.00,'PAgo Factura de venta #108'),(59,59,114,70.00,70.00,0.00,'PAgo Factura de venta #114'),(60,60,4,105.00,105.00,0.00,'Pago total a factura en este recibo '),(61,61,116,70.00,70.00,0.00,'PAgo Factura de venta #116'),(62,62,117,35.00,35.00,0.00,'PAgo Factura de venta #117');
/*!40000 ALTER TABLE `detalle_recibo_de_ingreso` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_salida_inventario`
--

DROP TABLE IF EXISTS `detalle_salida_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_salida_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `salida_inventario` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(200) CHARACTER SET latin1 COLLATE latin1_swedish_ci NOT NULL,
  `unidad` int NOT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `cantidad` decimal(12,2) NOT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `itbis` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `existencia` decimal(12,2) DEFAULT NULL COMMENT 'Existencia despues de la salida',
  `precio_compra` decimal(12,2) DEFAULT NULL,
  `precio_venta` decimal(12,2) DEFAULT NULL,
  `costo_unitario` decimal(12,2) DEFAULT NULL,
  `existencia_anterior` decimal(12,2) DEFAULT NULL COMMENT 'Existencia antes de la salida',
  `cantidad_solicitada` decimal(12,2) DEFAULT NULL,
  `almacen` int DEFAULT NULL,
  `nombre_almacen` varchar(80) DEFAULT NULL,
  `lote` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_det_salida_idx` (`salida_inventario`),
  KEY `fk_det_articulo_idx` (`articulo`),
  KEY `fk_det_unidad_idx` (`unidad`),
  KEY `fk_det_almacen_idx` (`almacen`),
  KEY `fk_det_art_empq_idx` (`articulo_empaque`),
  KEY `idx_det_sal_lote` (`lote`),
  CONSTRAINT `fk_det_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_det_art_empq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_det_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_det_sal_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_det_salida` FOREIGN KEY (`salida_inventario`) REFERENCES `salida_inventario` (`codigo`),
  CONSTRAINT `fk_det_unidad` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=198 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_salida_inventario`
--

LOCK TABLES `detalle_salida_inventario` WRITE;
/*!40000 ALTER TABLE `detalle_salida_inventario` DISABLE KEYS */;
INSERT INTO `detalle_salida_inventario` VALUES (1,1,39,'tomate bacelo',4,83,1.00,20.00,20.00,NULL,NULL,NULL,0.00,25.00,35.00,25.00,20.00,NULL,1,NULL,1),(2,2,39,'tomate bacelo',4,83,1.00,2.00,2.00,70.00,12.60,82.60,18.00,25.00,35.00,25.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(3,3,38,'MANZANA ROJA',1,82,1.00,10.00,10.00,NULL,NULL,NULL,0.00,50.00,70.00,50.00,10.00,NULL,1,NULL,2),(4,4,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,12.60,82.60,9.00,50.00,70.00,50.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(5,5,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,10.00,10.00,NULL,NULL,NULL,20.00,200.00,250.00,200.00,30.00,NULL,1,NULL,NULL),(6,6,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,1.00,1.00,250.00,45.00,295.00,9.00,200.00,250.00,200.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(7,7,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,5.34,35.00,17.00,25.00,35.00,25.00,18.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(8,7,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,8.00,50.00,70.00,50.00,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(15,14,39,'tomate bacelo',4,83,1.00,3.00,3.00,105.00,0.00,105.00,14.00,25.00,35.00,25.00,17.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(16,15,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,13.00,25.00,35.00,25.00,14.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(23,22,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,12.00,25.00,35.00,25.00,13.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(24,23,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,7.00,50.00,70.00,50.00,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(37,36,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,1.00,1.00,250.00,38.14,250.00,8.00,200.00,250.00,200.00,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(38,36,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,6.00,50.00,70.00,50.00,7.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(39,37,39,'tomate bacelo',4,83,1.00,10.00,10.00,350.00,0.00,350.00,2.00,25.00,35.00,25.00,12.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(40,38,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,1.00,25.00,35.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(41,38,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,1.00,1.00,250.00,38.14,250.00,7.00,200.00,250.00,200.00,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(75,72,39,'tomate bacelo',4,83,1.00,2.00,2.00,70.00,0.00,70.00,0.00,25.00,35.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(76,73,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,4.00,25.00,35.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',186),(88,78,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,3.00,25.00,35.00,25.00,4.00,NULL,2,'DISPONIBLE PARA LA VENTA',186),(89,79,39,'tomate bacelo',4,83,1.00,3.00,3.00,105.00,0.00,105.00,0.00,25.00,35.00,25.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',186),(90,80,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,5.00,50.00,70.00,50.00,6.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(93,83,2,'LECHE RICA LISTA MIL ',1,62,1.00,5.00,5.00,NULL,NULL,NULL,5.00,75.95,90.00,75.95,10.00,NULL,1,NULL,187),(94,84,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,4.00,75.95,70.00,75.95,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(95,85,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,3.00,75.95,70.00,75.95,4.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(96,86,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,2.00,75.95,70.00,75.95,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(97,87,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,2.00,75.95,70.00,75.95,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(98,88,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,1.00,75.95,70.00,75.95,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(100,90,39,'tomate bacelo',4,83,1.00,3.00,3.00,105.00,0.00,105.00,17.00,25.00,35.00,25.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(101,91,38,'MANZANA ROJA',1,82,1.00,2.00,2.00,140.00,21.36,140.00,3.00,50.00,70.00,50.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(102,92,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,16.00,25.00,35.00,25.00,17.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(103,93,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,2.00,50.00,70.00,50.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(104,94,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,1.00,50.00,70.00,50.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(106,96,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,0.00,75.95,70.00,75.95,1.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(109,99,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,15.00,25.00,35.00,25.00,16.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(110,100,39,'tomate bacelo',4,83,1.00,2.00,2.00,70.00,0.00,70.00,13.00,25.00,35.00,25.00,15.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(111,101,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,12.00,25.00,35.00,25.00,13.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(112,102,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,11.00,25.00,35.00,25.00,12.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(113,103,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,10.00,25.00,35.00,25.00,11.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(114,104,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,1.00,1.00,250.00,38.14,250.00,7.00,200.00,250.00,200.00,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(115,105,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,9.00,25.00,35.00,25.00,10.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(116,106,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,8.00,25.00,35.00,25.00,9.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(117,107,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,7.00,25.00,35.00,25.00,8.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(118,108,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,6.00,25.00,35.00,25.00,7.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(119,109,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,5.00,25.00,35.00,25.00,6.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(120,110,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,4.00,25.00,35.00,25.00,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(121,111,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,3.00,25.00,35.00,25.00,4.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(122,112,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,2.00,25.00,35.00,25.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(123,113,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,1.00,25.00,35.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(124,114,39,'tomate bacelo',4,83,1.00,1.00,1.00,35.00,0.00,35.00,0.00,25.00,35.00,25.00,1.00,NULL,2,'DISPONIBLE PARA LA VENTA',188),(125,115,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,0.00,50.00,70.00,50.00,1.00,NULL,2,'DISPONIBLE PARA LA VENTA',2),(128,118,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,49.00,50.00,70.00,50.00,50.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(129,119,38,'MANZANA ROJA',1,82,1.00,2.00,2.00,140.00,21.36,140.00,47.00,50.00,70.00,50.00,49.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(132,122,38,'MANZANA ROJA',1,82,1.00,2.00,2.00,140.00,21.36,140.00,45.00,50.00,70.00,50.00,47.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(133,123,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,44.00,50.00,70.00,50.00,45.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(134,124,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,43.00,50.00,70.00,50.00,44.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(135,125,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,42.00,50.00,70.00,50.00,43.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(136,126,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,41.00,50.00,70.00,50.00,42.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(137,127,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,40.00,50.00,70.00,50.00,41.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(138,128,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,39.00,50.00,70.00,50.00,40.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(139,129,38,'MANZANA ROJA',1,82,1.00,2.00,2.00,140.00,21.36,140.00,37.00,50.00,70.00,50.00,39.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(141,131,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,NULL,NULL,NULL,4.00,75.95,90.00,75.95,5.00,NULL,1,NULL,187),(142,132,2,'LECHE RICA LISTA MIL ',1,62,1.00,4.00,4.00,NULL,NULL,NULL,0.00,75.95,90.00,75.95,4.00,NULL,1,NULL,187),(143,133,2,'LECHE RICA LISTA MIL ',1,62,1.00,1.00,1.00,70.00,10.68,70.00,4.00,75.95,70.00,75.95,5.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(144,134,40,'YUCA ROJA',4,84,1.00,3.00,3.00,105.00,0.00,105.00,47.00,25.00,35.00,25.00,50.00,NULL,2,'DISPONIBLE PARA LA VENTA',190),(148,138,27,'FOSFORO',2,88,20.00,20.00,1.00,NULL,NULL,NULL,180.00,10.00,15.00,10.00,200.00,NULL,1,NULL,NULL),(149,139,27,'FOSFORO',1,87,1.00,4.00,4.00,60.00,9.15,60.00,16.00,10.00,15.00,10.00,20.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(150,140,27,'FOSFORO',1,87,1.00,2.00,2.00,30.00,4.58,30.00,14.00,10.00,15.00,10.00,16.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(151,141,40,'YUCA ROJA',4,84,1.00,2.00,2.00,70.00,0.00,70.00,45.00,25.00,35.00,25.00,47.00,NULL,2,'DISPONIBLE PARA LA VENTA',190),(152,142,40,'YUCA ROJA',4,84,1.00,1.00,1.00,35.00,0.00,35.00,44.00,25.00,35.00,25.00,45.00,NULL,2,'DISPONIBLE PARA LA VENTA',190),(153,143,27,'FOSFORO',1,87,1.00,1.00,1.00,15.00,2.29,15.00,13.00,10.00,15.00,10.00,14.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(154,144,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,36.00,50.00,70.00,50.00,37.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(155,145,27,'FOSFORO',1,87,1.00,10.00,10.00,150.00,22.88,150.00,3.00,10.00,15.00,10.00,13.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(156,146,27,'FOSFORO',1,87,1.00,1.00,1.00,15.00,2.29,15.00,2.00,10.00,15.00,10.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(157,147,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,35.00,50.00,70.00,50.00,36.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(158,148,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,13.00,13.00,NULL,NULL,NULL,7.00,200.00,250.00,200.00,20.00,NULL,1,NULL,NULL),(159,149,2,'LECHE RICA LISTA MIL',1,62,1.00,4.00,4.00,280.00,42.71,280.00,0.00,75.95,70.00,75.95,4.00,NULL,2,'DISPONIBLE PARA LA VENTA',187),(160,150,2,'LECHE RICA LISTA MIL',1,62,1.00,3.00,3.00,NULL,NULL,NULL,0.00,75.95,90.00,75.95,3.00,NULL,1,NULL,191),(161,151,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,7.00,7.00,NULL,NULL,NULL,0.00,200.00,250.00,200.00,7.00,NULL,1,NULL,NULL),(162,151,27,'FOSFORO',1,87,1.00,38.00,38.00,NULL,NULL,NULL,142.00,10.00,15.00,10.00,180.00,NULL,1,NULL,NULL),(163,152,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,80,1.00,4.00,4.00,1000.00,152.54,1000.00,10.00,200.00,250.00,200.00,14.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(164,153,27,'FOSFORO',1,87,1.00,20.00,20.00,300.00,45.76,300.00,20.00,10.00,15.00,10.00,40.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(165,154,27,'FOSFORO',2,88,20.00,20.00,1.00,NULL,NULL,NULL,122.00,200.00,15.00,200.00,142.00,NULL,1,NULL,NULL),(166,155,38,'MANZANA ROJA',1,82,1.00,5.00,5.00,NULL,NULL,NULL,31.00,50.00,70.00,50.00,36.00,NULL,1,NULL,192),(167,156,27,'FOSFORO',1,87,1.00,1.00,1.00,NULL,NULL,NULL,19.00,10.00,15.00,10.00,20.00,NULL,2,NULL,NULL),(168,157,27,'FOSFORO',2,88,20.00,20.00,1.00,NULL,NULL,NULL,122.00,200.00,15.00,200.00,142.00,NULL,1,NULL,NULL),(169,158,27,'FOSFORO',1,87,1.00,1.00,1.00,NULL,NULL,NULL,121.00,10.00,15.00,10.00,122.00,NULL,1,NULL,NULL),(170,159,27,'FOSFORO',2,88,20.00,20.00,1.00,NULL,NULL,NULL,101.00,200.00,15.00,200.00,121.00,NULL,1,NULL,NULL),(173,161,9,'CERVESA PRESIDENTE PQ',1,92,1.00,48.00,48.00,NULL,NULL,NULL,0.00,55.00,75.00,55.00,48.00,NULL,1,NULL,NULL),(174,162,9,'CERVESA PRESIDENTE PQ',1,92,1.00,12.00,12.00,900.00,137.29,900.00,36.00,55.00,75.00,55.00,48.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(175,163,9,'CERVESA PRESIDENTE PQ',1,92,1.00,12.00,12.00,900.00,137.29,900.00,24.00,55.00,75.00,55.00,36.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(176,164,9,'CERVESA PRESIDENTE PQ',1,92,1.00,12.00,12.00,900.00,137.29,900.00,12.00,55.00,75.00,55.00,24.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(177,165,9,'CERVESA PRESIDENTE PQ',1,92,1.00,5.00,5.00,375.00,57.20,375.00,7.00,55.00,75.00,55.00,12.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(178,166,9,'CERVESA PRESIDENTE PQ',3,96,12.00,24.00,2.00,NULL,NULL,NULL,44.00,660.00,75.00,660.00,68.00,NULL,1,NULL,NULL),(179,167,9,'CERVESA PRESIDENTE PQ',3,96,12.00,24.00,2.00,1800.00,274.58,1800.00,7.00,660.00,900.00,660.00,31.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(180,168,9,'CERVESA PRESIDENTE PQ',3,96,12.00,12.00,1.00,NULL,NULL,NULL,32.00,660.00,75.00,660.00,44.00,NULL,1,NULL,NULL),(181,169,9,'CERVESA PRESIDENTE PQ',3,96,12.00,12.00,1.00,900.00,137.29,900.00,7.00,660.00,900.00,660.00,19.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(182,170,9,'CERVESA PRESIDENTE PQ',1,92,1.00,1.00,1.00,75.00,11.44,75.00,30.00,55.00,75.00,55.00,31.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(183,171,9,'CERVESA PRESIDENTE PQ',3,96,12.00,48.00,4.00,NULL,NULL,NULL,224.00,660.00,75.00,660.00,272.00,NULL,1,NULL,NULL),(184,172,9,'CERVESA PRESIDENTE PQ',3,96,12.00,24.00,2.00,1800.00,274.58,1800.00,54.00,660.00,900.00,660.00,78.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(185,173,9,'CERVESA PRESIDENTE PQ',3,96,12.00,12.00,1.00,900.00,137.29,900.00,42.00,660.00,900.00,660.00,54.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(186,174,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,34.00,50.00,70.00,50.00,35.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(187,174,27,'FOSFORO',1,87,1.00,1.00,1.00,15.00,2.29,15.00,38.00,10.00,15.00,10.00,39.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(188,175,9,'CERVESA PRESIDENTE PQ',1,92,1.00,1.00,1.00,75.00,11.44,75.00,41.00,55.00,75.00,55.00,42.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(189,176,9,'CERVESA PRESIDENTE PQ',1,92,1.00,15.00,15.00,1125.00,171.61,1125.00,26.00,55.00,75.00,55.00,41.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(190,177,27,'FOSFORO',1,87,1.00,2.00,2.00,30.00,4.58,30.00,36.00,10.00,15.00,10.00,38.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(191,178,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,33.00,50.00,70.00,50.00,34.00,NULL,2,'DISPONIBLE PARA LA VENTA',189),(192,179,27,'FOSFORO',1,87,1.00,13.00,13.00,195.00,29.75,195.00,23.00,10.00,15.00,10.00,36.00,NULL,2,'DISPONIBLE PARA LA VENTA',NULL),(193,180,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,50.00,9.00,59.00,32.00,50.00,NULL,50.00,33.00,NULL,1,'ALMCEN  PRINCIPAL',192),(194,181,2,'LECHE RICA LISTA MIL',1,62,1.00,1.00,1.00,70.00,10.68,70.00,2.00,75.95,70.00,75.95,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',191),(195,182,39,'TOMATE BACELO',4,83,1.00,1.00,1.00,35.00,0.00,35.00,2.00,25.00,35.00,25.00,3.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(196,183,39,'TOMATE BACELO',4,83,1.00,1.00,1.00,35.00,0.00,35.00,1.00,25.00,35.00,25.00,2.00,NULL,2,'DISPONIBLE PARA LA VENTA',1),(197,183,38,'MANZANA ROJA',1,82,1.00,1.00,1.00,70.00,10.68,70.00,33.00,50.00,70.00,50.00,34.00,NULL,2,'DISPONIBLE PARA LA VENTA',189);
/*!40000 ALTER TABLE `detalle_salida_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_traslado_inventario`
--

DROP TABLE IF EXISTS `detalle_traslado_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_traslado_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `traslado` int NOT NULL,
  `articulo` int NOT NULL,
  `descripcion_articulo` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `unidad` int DEFAULT NULL,
  `nombre_unidad` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cantidad_enviada` decimal(12,2) NOT NULL,
  `cantidad_recibida` decimal(12,2) DEFAULT '0.00',
  `costo_unitario` decimal(12,2) NOT NULL DEFAULT '0.00',
  `precio_compra` decimal(12,2) NOT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_fisica_base` decimal(12,2) DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `itbis` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `existencia_anterior` decimal(12,2) DEFAULT NULL,
  `lote` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_det_traslado_articulo` (`articulo`),
  KEY `fk_det_traslado_cabecera` (`traslado`),
  KEY `fk_det_traslado_unidad_idx` (`unidad`),
  KEY `fk_det_traslado_art_empq_idx` (`articulo_empaque`),
  KEY `idx_det_tra_lote` (`lote`),
  CONSTRAINT `fk_det_tra_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_det_traslado_art_empq` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_det_traslado_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_det_traslado_cabecera` FOREIGN KEY (`traslado`) REFERENCES `traslado_inventario` (`codigo`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_det_traslado_unidad` FOREIGN KEY (`unidad`) REFERENCES `unidad` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_traslado_inventario`
--

LOCK TABLES `detalle_traslado_inventario` WRITE;
/*!40000 ALTER TABLE `detalle_traslado_inventario` DISABLE KEYS */;
INSERT INTO `detalle_traslado_inventario` VALUES (1,1,39,'tomate bacelo',4,'LIBRA',20.00,20.00,25.00,25.00,83,1.00,0.00,NULL,NULL,NULL,20.00,1),(2,2,38,'MANZANA ROJA',1,'UNIDAD',10.00,10.00,50.00,50.00,82,1.00,0.00,NULL,NULL,NULL,10.00,2),(3,3,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,'UNIDAD',10.00,10.00,200.00,200.00,80,1.00,20.00,NULL,NULL,NULL,30.00,NULL),(4,4,2,'LECHE RICA LISTA MIL ',1,'UNIDAD',5.00,5.00,75.95,75.95,62,1.00,5.00,NULL,NULL,NULL,10.00,NULL),(5,5,2,'LECHE RICA LISTA MIL ',1,'UNIDAD',1.00,1.00,75.95,75.95,62,1.00,1.00,NULL,NULL,NULL,5.00,NULL),(6,6,2,'LECHE RICA LISTA MIL ',1,'UNIDAD',4.00,4.00,75.95,75.95,62,1.00,4.00,NULL,NULL,NULL,4.00,NULL),(7,7,27,'FOSFORO',2,'PAQUETE',1.00,1.00,200.00,200.00,88,20.00,20.00,NULL,NULL,NULL,200.00,NULL),(8,8,2,'LECHE RICA LISTA MIL',1,'UNIDAD',3.00,3.00,75.95,75.95,62,1.00,3.00,NULL,NULL,NULL,3.00,NULL),(9,9,37,'CAFE SANTO DOMINGO DE 1/2 LB',1,'UNIDAD',7.00,7.00,200.00,200.00,80,1.00,7.00,NULL,NULL,NULL,7.00,NULL),(10,9,27,'FOSFORO',1,'UNIDAD',38.00,38.00,10.00,10.00,87,1.00,38.00,NULL,NULL,NULL,180.00,NULL),(11,10,27,'FOSFORO',2,'PAQUETE',1.00,1.00,200.00,200.00,88,20.00,20.00,NULL,NULL,NULL,142.00,NULL),(12,11,9,'CERVESA PRESIDENTE PQ',1,'UNIDAD',48.00,48.00,55.00,55.00,92,1.00,48.00,NULL,NULL,NULL,48.00,NULL),(13,12,9,'CERVESA PRESIDENTE PQ',3,'CAJA',2.00,2.00,660.00,660.00,96,12.00,24.00,NULL,NULL,NULL,68.00,NULL),(14,13,9,'CERVESA PRESIDENTE PQ',3,'CAJA',1.00,1.00,660.00,660.00,96,12.00,12.00,NULL,NULL,NULL,44.00,NULL),(15,14,9,'CERVESA PRESIDENTE PQ',3,'CAJA',4.00,4.00,660.00,660.00,96,12.00,48.00,NULL,NULL,NULL,272.00,NULL);
/*!40000 ALTER TABLE `detalle_traslado_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `devolucion_proveedor`
--

DROP TABLE IF EXISTS `devolucion_proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `devolucion_proveedor` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` datetime NOT NULL,
  `proveedor` int NOT NULL,
  `almacen` int NOT NULL,
  `tipo_liquidacion` varchar(20) NOT NULL,
  `motivo` varchar(20) NOT NULL,
  `observacion` varchar(250) DEFAULT NULL,
  `factura_compra` int DEFAULT NULL,
  `sub_total` decimal(14,2) NOT NULL DEFAULT '0.00',
  `itbis` decimal(14,2) NOT NULL DEFAULT '0.00',
  `total` decimal(14,2) NOT NULL DEFAULT '0.00',
  `credito_aplicado` decimal(14,2) NOT NULL DEFAULT '0.00',
  `credito_disponible` decimal(14,2) NOT NULL DEFAULT '0.00',
  `caja_turno` int DEFAULT NULL,
  `salida_inventario` int DEFAULT NULL,
  `entrada_inventario` int DEFAULT NULL,
  `anulada` bit(1) NOT NULL DEFAULT b'0',
  `fecha_anulada` datetime DEFAULT NULL,
  `motivo_anulacion` varchar(250) DEFAULT NULL,
  `usuario` varchar(60) DEFAULT NULL,
  `fecha_creacion` datetime NOT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_devprov_proveedor` (`proveedor`),
  KEY `fk_devprov_almacen` (`almacen`),
  KEY `fk_devprov_factura` (`factura_compra`),
  CONSTRAINT `fk_devprov_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_devprov_factura` FOREIGN KEY (`factura_compra`) REFERENCES `factura_de_compra` (`codigo`),
  CONSTRAINT `fk_devprov_proveedor` FOREIGN KEY (`proveedor`) REFERENCES `proveedor` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `devolucion_proveedor`
--

LOCK TABLES `devolucion_proveedor` WRITE;
/*!40000 ALTER TABLE `devolucion_proveedor` DISABLE KEYS */;
/*!40000 ALTER TABLE `devolucion_proveedor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `documento`
--

DROP TABLE IF EXISTS `documento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `documento` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `numero_documento` int DEFAULT NULL,
  `tipo_documento` int DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL,
  `fecha_actualizacion` timestamp NULL DEFAULT NULL,
  `comentario` text CHARACTER SET latin1 COLLATE latin1_swedish_ci,
  `anulada` bit(1) DEFAULT NULL,
  `fecha_anulada` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `usuario` int DEFAULT NULL,
  `nombre_usuario` varchar(80) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `anulada_por` varchar(80) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_ent_inv_sec_doc` (`secuencia_documento`) USING BTREE,
  KEY `fk_ent_inv_tipo_doc` (`tipo_documento`) USING BTREE,
  KEY `fk_ent_inv_usuario` (`usuario`) USING BTREE,
  CONSTRAINT `fk_ent_inv_sec_doc_copy` FOREIGN KEY (`secuencia_documento`) REFERENCES `secuencia_documento` (`codigo`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_ent_inv_usuario_copy` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `documento`
--

LOCK TABLES `documento` WRITE;
/*!40000 ALTER TABLE `documento` DISABLE KEYS */;
/*!40000 ALTER TABLE `documento` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `empresa`
--

DROP TABLE IF EXISTS `empresa`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `empresa` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(120) NOT NULL,
  `diereccion` varchar(200) NOT NULL,
  `telefono` varchar(25) NOT NULL,
  `logo` blob,
  `rnc` varchar(15) NOT NULL,
  `fecha` datetime NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `empresa`
--

LOCK TABLES `empresa` WRITE;
/*!40000 ALTER TABLE `empresa` DISABLE KEYS */;
INSERT INTO `empresa` VALUES (1,'COLMADO LA SINPATIA','C/29  NO 10  LAS COLINAS SANTIAGO','809-5759786',_binary 'ÿ\Øÿ\à\0JFIF\0\0\0\0\0\0ÿ\Û\0„\0		\n\n	\r\r\r \"\" $(4,$&1\'-=-157:::#+?D?8C49:7\n\n\n\r\r\Z\Z7%%77777777777777777777777777777777777777777777777777ÿÀ\0\0\0þ\"\0ÿ\Ä\0\0\0\0\0\0\0\0\0\0\0\0\0\0ÿ\Ä\0H\0	\0\0\0!1AQaq\"‘¡2BRb±Á#r‚’\Ñ3¢²\Â\á\ð$C%6DUcs“”\ñÿ\Ä\0\0\0\0\0\0\0\0\0\0\0\0\0ÿ\Ä\05\0\0\0\0\0\0\0!1AQa\ð\"q¡±Á2‘\ÑBC#3b\árÿ\Ú\0\0\0?\0¼h¢ŠŠ(¢„\"Š(¡\\CM©\Çµ	Q\îV\Þe\Þ\õ•\ÈÅ‡CPRr„:‚\Ú\0m\ÂG?8\ì\ÍZ´T\ÌY]U,zÁk\ä¨W¡>‡–†˜’\ê¢¿gX\Ý\ãŒWT\ëø\Ø\\¦K¯û\Éa-•)(\ï^>¯€\çÏ•^Ÿ®u\\k,r\Æ\í\î¨pm\'\nY\î\Ï`\ï>”@l,Å´ƒ‰\ëìªG‡›]U®%Mº•6	À+F{¸\×Ê‘´@›ª\æý#xZ½…\n\Â\Z„«\ð¤v\õs<¼¸\0:°\0\0(€g\ZR)\Ã\ÜX~¡¶\Û%]m¦\r \Þ\÷XÔ“6—e\Â\öˆ`—\îºÂ¸4\÷ƒ\Ý\çQÇÁ\æ+®%\ÒtEÌ•‘\÷w$úÒ»8”¶\ñ~{°˜ƒ­(6\ä¹v,p(P=\Å&»\â\Ú\×:\Z‰\Å\öŽe\\\n‡aO\ô4\Ëg½µq=R\Ó\ÕHû™\ÈWˆ?¥J\ÖEN”š3€³‡;ü-Šm­\Æ‰§’I³\\µ\É(u·:…+6Rr“\Þ}:¥AI\nI$d\Ú+\í—WRÚ‡c\r±ßžÕ«GL\êv\à.¸\Ý\ÉQE(›EVº\Û(\Þ\óˆm=\ëP€	\È.egPÚ¹\Ç~ˆm £\Õu\áE=™Á\ã]‚\ín\'\Ü\Ç\óŠ\Â\ì\Ê.V§\Â\Ò\á\Æ\ä(#Ž?OZr”¾žv½Àt¥Ql\ð=Œ ›$J²z;„mViw‰\ë\r2úB\Ò\Ø\ÚA;žO¦;\ê¸l¤-*Z\Ò%\n\Î\àjZV 2¶d\ÈR\Õ!m\'`\à„6\Ç	€\ã·\á^\Ò7›¯\'\Ú\Çb+K~“ž_x©\ÐHaŒ\ð@\ï?ˆ\öŸJ‰­\ñ#*SÁ¤º\ÃDý§\Ý\r§\âi\Â\Õ\Ñ\ã\Ò/L¸\Ç\örr¤\Æ\Ê\÷Ž\à®\óÁ®¹\æë’Jn3Y\èQ®KZž\Ó\ñ±ƒ-Å©Y_pJ²	\ï\Æ\0«¦\Ð\Êm!(@ä”Œ\éXEŒ\Ì8\ÍÆŠ\ÚZe´\íB8[i\Ö3²ÕŠ<\r²(¢Šš±QEEQBEP„QEq\Ý\îq¬\ö\×\ç\Í^\ÖYN\ãŽd\ö\ÞI\à(F\Õ­µ;\Zj\Ô]>ü·²˜\Í}\ã\ÚO€\È\Ïú\Õ9i‡/T\Þ\Ö\ô\×´g|—sŒ\'±)\î\Ï!\Ý\Ä\×%þ\ñ7PÝœ/*qÃµ¦S\Ä6Ÿ²„ÿ\0¾$š±´\õ­6‹[Q°:\ãï¼¡Ú³\Ï\ÐrUƒ¥«-\Äß¨\ä9q=rZt\ñXYH2\Ûl¶\ÛM!(m°”$`$ÁH(\Þ\É)m)Ä­Ü’°žH\Ï3\ÚqùÕ‚9Š®\Ü^qj\É\Ü\â½\ã\ÚsÇd\è[—¼ß‡\ÊCM\Û¸ü)fmjº\ÚÛ“	”\Ù\ê\Ü\ðpG\Ìy\×\î2b\\\Ýe\ÂT‘\àG\õ\Í2iF”Ý¤-CcŠP\ò\åúV:ŠÎ¹ÀI\ÆB´£\ï§\ÃÆ­Ž»Y\çº.:\ä=<2Pc£0w‰ëŸ¯ŠPB”…¥m¨¥i9J‡0i\ö\Ñ;\Û\à6ùÀ_\ÕXŠ\ï>´\ÜGW	ùa\'«ahB\ò9gú|\éÓ¢·‡´\Ü#¨v!Ô’9q þ•£WB+[{)]R\è%¶â¥‘Kƒ(Ž\éûMd¨2\Ò2¨\Îÿ\0.i¶¾UC\ô\ìV\Í\æþKk·;‚K ƒ‚#°\ÑN/0\Ó\é\Ú\óiXüB•5M’\à¨\Ý]‘AÀz\ÂV@\î§4Œúf\ã®>\ÖVv\æ\á$Œ\Ò\Å\çP†T¸\ð0§:x„ž\á\Þ~T°\ó®>\áq\÷\âþ\ò\ÎMN@\Ó©\Ïù\å%¦“\ö[9Q\ð\ð¬&X§½!Jb3M²=\Ö\ÐÙŸ\Ó\çL\ÓIENp1\Âû\Ï_,J˜\ëj7´\ò|¨:Í‡œŽ\àr;‹ic\í!X55L\ÉS™š´2\Êx’•O\è<\ë‚\î–S$¦2™\êî¶–Õ¸ã¼ž\óN2¦)_«a¿	G\Ò\Ë5\á\År<\áu\Õ8 ¥£=§…‹\Ë°_XWV•’pNqù\Zg \rkž\ërVÖ‹aÄ—Ðµ¶¼”+iP\î\Ïe4G×—(5tx\Í\r¨e-¨\ày\î\ÏE^fFjT_bq—R…uù\n\n“¸\ô}<¥§­\Êd¤cº\ç\öJ\í	V=\äù\ñ\ó«kµ\\\Ø\æe\ì,¥,\Ý\"\Æ}ij\ï\ÙIÿ\0¬ƒ¹¿^\Ñó§„©+HRRH\È \äU¿£\éÎ°ûs\ËL:=\æm\Í\ã<ŠTœŽGÊ˜4M²ýe\n…q.	h¡\ÝÅ¥w\Ý?#\çL\Æ\ç\ìpM\Âùv<&\Ú(¢®M\"Š(¡¢Š(B(¢ŠŠ¦:X\Ô_I]…¢2É‹Ys–\ö?\Ê<\É\î«;WÞ…ƒOK¸su	\Ú\Ê{\ÜQ\Â~g>B¼\î¥)J*qJZ\ÔIR”rTO2|j‰¹3NËœE0\è[x™y\ö…Œµ=g¾~¯\ê}*È¥\Ý	Ù¬)xŒ.J\Ô\á\òhü³\ëLUá´œúÚ—p}¿\êÔŒY¨\é1ß¾\Ý\\\Âz¸\í«i pm ýQ\âyú\æœ\ëšm–\Ãm !°\n®–«³‡Ž\ñ\Øx%\ê©{Ahqî£Šú\Ûhi´¶\ÚBP@\ì¤\ì\ð§®Ø \òûÇ»Ê£Ò’¥¤eJ8Æ›\ã2˜\ñ\Ûe<1\æ{M=¡¨…L\Å\ïÍ­\õ+µR\êÙ…»\Ô6§³¢]†\æ\Ô(\é\ö—Àw.-8Ç®ŠP\è¹\nÉ¤…\'lmª`ƒ¼p><\rY•\ÊÅ¶${„‰\ì´\"JR—T>\Þ\Ü\àã¿?*\ö%—pr\Â|7<n]TQEM^Š(¢„({\Ü\0¤™L§\n\Ú\Ú;\éj\á5›|e>ù\à8%#š\Ïp§\Þ`Œƒ\ÌU7¬$¥\Û\äˆì¨˜\ñ”[@\ñ\í?•\ç«\ôKd¨lÉ§o\\\ÕÏ¯0@Fý\Ýr\\œ›Š\É}xo<\ZI\÷G\õ\ó5É‚Ž—ÿ\0¢¾SE¢\Ð\Ì\Ë<C#8\ë”\é\íXÏ «¦š*8\ÆVnÌ–40\ËY!\Î\îÛšZ-©-!\Å%yÛŸµŽ\ß*–°BE\Æ\ÎœÍ¥ ý\ÓÄƒ\è@®}B n\Ï! %\r¶„Ž\0\09‰©­\'\ì\êiÕ¶\n\÷R\êsÀ\ã8P\î\Ï\éK\ÖL\îÇ¬c\á˜!3Cmhm\ö_\Ï\"OD7å ¿§&®4T\äpO\Ç\ßG¡\ã\ê{ªÏªR-\ë±M\Ê!!{‘%±\Ë\'’“\äp¬þ\õ^–\éŒ\Ü`G›[™\Ú\\A\ð#5µG0š¸oJ¢<.ºè¢Š)´º(¢ŠŠ(¢„\"Š(¡¢Š(B©úhº\ï™\Ð\Úý\Ö\Ðdºy\ÊS\ò\nø\Õh¬\à\íW`\ñ©\íu8\Ü5u\Ñ\ì\å(x²${¿˜\'Ö¢\íu\÷8l\ï¡8þ!H\Êû\ã¹h\Æ\Û4mÂŽ\"Cb2y4\ÚQ\ð­\ÔfŠù\ñ$›”ú(¢Šº\í(\\Xp«\à)¦–l§&³\Ú>T\Í^\Ã\ôø™\Çý¾Ë­ÿ\0 \ðEQ[©4QE!QEA8<‡\Z¡\ã\îŸ=½\ÜU!\àU\ã¸\äþf¯‚7;\Æ* \ÓvY	\Ô\Ç\ÐP\ËEA½ÃŠ\Ô=Ó\0{{\é!(Š\"\ó¸ø—’M+Y,mº}oMwÚLfœ)…\Ì\ËÆ›”¡!(HJ@À\0`_h¯SW%C~\å¿MI3Hf\ô™ªc)›™{\ã\é\n\Äp#\òøÔ†’Ž\ã]sª\0´\êPP°r<;LÜ µqŒX{#ŽR¡\Í\'¼Tfœ‹.\Ò\ãI`)R\â•g ‘\ð)\óV% 1\ß1o1q±g\nCx’\Ý\Ó#cµD\ô-À”©m\ç‚?#M]=ªÀý¹j%p]\÷r~\Â\òG\Ïp\ô¨=|\Ð^Ÿ+\ím\ô+\ó­GtE4\ÆÕ†7Ù™H>*O¼>[«cA\Ézp8>~SµM¸*ì¢Š+}f\"Š(¡¥\ím©F˜µ¢PŽu\×:¶Ò¥mH8\'$\÷`S\rsKƒc‘Ü”\Â]Tw:Æ·}•`Œü	®:\ö\É[˜×ƒ ¸\àª\ôt“¨•‡iŽ¦\Ï\"w\×d^•Ôž\ìø#,¿\Ç>J\ó«\n\í9»]®T\çq²;JYøª­\è\âW\×u¿\ß\Ë*Œ\Ø\êÖ·À(Þ²³Ç‡jqû\ÕC±4u³¥š\'\È\èl¶rN\ä\Ê\ÏJ6%£.±=¥}\Õ2\ä£L\öK\Ã7›;W6q¶]\n!.¸m$qÇ•A/Kè«Œ#rDX¦\"RV^Žú›@™;Tq©X\ÏÀ•§^oO8\Ë\Ì6\Â\Úe\Ô\'‚|.ucK¯™HTŠb\Ï\ì±À\ß;\ì—ž\ÚvI\áÖ­Nþ#“ù\×tm9¹\Ç+µÚ¦;¸{Ž%;\æ¢ÀÕ™¦´]ŸI\Ûº\ê‡Yr[i—8¶\É\Ç\ÕJ~Ò¼qž\à+š\ëÒªƒŠM¦Üž¨rzR\ðO\ðŽ^¦©h!\ÎV\Ç\Õ¶\ãŽ\ä°\ÂúF°±™\ÖW\çF@ûiK«Í²U\ñ¾3\Òs\0*\ÐúV	\n\r:•`\÷q\Ñ¤K\ó(nv¹8S\í2\ã`y”Ÿˆ\ó­=\'i\Ën£\Ó\ñe‘)\ö–›\ëR\í¬>\òxø\ð\"¢t~Žª~ +eL\Ñ\Õ\Ò\ñ\Ë\î \Òt{–¹„þ% ~¦¹\é9\î>\Ïhlw$ù&(¦ú{G7ø\ï\æ)3[9Þœ¿þ—~C¡\Ø\í@d¤\å?²R±\ñUm=+\ê\âA\ö¨ƒÀEü\é^\Åg¹µnµ´\æO„¥#š”{\0ÿ\0|M?»Ð­\á1\ÊÚ»Áq\ìd¦–”“Ý»øiØ©©i†4SŸ$™“u\Ã¦\rNÒÕ¶B{‹\nAø…SE›¦{{\ÊJ/V\Ç\â\Í\Ø\ê\ë<Hà¯€5R^m3\ìw ]#©‰\ã´\ñ\nŠI\í5\ÅW˜cpØ¡ˆ…\ê\ËE\â\Ûz\í6©¬Jk‘-,“\ÜG0|\rwW“­·	¶©‰™l”\ìY)\ä\ãJÁ\ò=„xph\î–\â\ÊKq5:SG\0& ~\É~*c\òò¥¤§-Í¹©‡‚­\Z+]m\ö\ë.!\Æ\Ö2•¡@…\ðG:Ê–SE,ÞK“Ô”ck`#‡,\ó?N\ÜeˆqŠøo<;\Í*I%G$\ñ\'¾¼\ß\ê\n¡„S»O\Â~Š3r\òŠ(¢¼²\ÑE\ß\Ôü¶úÀR\Ûg‘Wme*\Í%„§k©\ö\óøSƒG\Õ\õ¡‡^j­ta\ØošT\Ö)Ý¦¦ø‚\ÓI:-\ïg\Õ\ÖwI\à%%?Í”ÿ\0šžuiÆ›ŸûƒüB«{:Š/V\Õ\'šf2Gÿ\0\"ksAŸ\ìý|\\\Â\ë\Ò\ôQEzuŠ(¢„\"Š(¡	¥Ûˆ§Z„1\à\î#\Þ?0Ÿ*jc\ô.„²\ÙÇºü²fIH\æ{@>¥?\Ë]ý!ƒz×–\Ë8ú‰KhW\ñ«+þ\êE\Z\Ñ\r»\Òm­‰«CQR\Û\'.(%!	+Q\ç\Ã¥žnI\ò^’¢8\âi\æ\ó\ñ\×%Õ«1¦:<ƒeB‚dJ\Â^\ï#\ë¸~$ZŸ\Ð\ñ˜Óš%¹s”\ZA–ú\È\ä?—h¤~§®ÚŠ\Ôì ¦¡\Î\ÃQ’\à)\Ã{\ÂJŽygw€Ûž5\'\Ò\Õ\çaŒ BC\Ò\0þ\â~Dÿ\0-€$\ðP0:h\ã†ù¼—8\õ\ÕÒ–«Ô’µÁRd7¼\õgƒi\ï?ˆ\öŸJ|\Ð\Z¨\Ì7u½0)`)˜\î†G0Hûß—+tma‹\ï´HFè°\âÁ³\õS\òÏ ï«¨$\àd\Ñ1wœ)T h¥‡.?\ÊZ\ékP´„\ô¹\Ò\Ô6ž\ò®!“\éP]œ\è˜xå€§\ñ»–6ü\óJ!jA»¢(®L¥¿\õTy¯Ç¸xyÕ¥\íLÙ´„xw´+”ÁNU•,\ðÀ\Î=*mv).7%ç‡³\Ð5Žúœonº\Íy²\×e»Ïˆ‡aZ§\Èohý£Q–¤ž\à`\×;\ì=\âÌ¦a\ÑÍ·›(P\ô<j\ôºt§3Å«U¿¯Ž\ßµ\×:¤‘øF<Ws‚\Ë\ÒvžË‘ú™¬Œ!K\0¹d{ªJ»R~|A§›Z\×:\Ë6]QzÇ¶Á/\ô#ln\Ýa¹jI„%/e\r¨ª\Óy\ÜGš³ü¢£-Z§QÜµ;Á\àe\É\Âc¹\ï6„œm\ðOh\ãÃ4\ërÞ˜\Ð0l1U…8„G\È\íJFV}yC\ôEjn\ònn\'(ˆŽ­³ø\×\Ï\àŸ\ñRs¼\É-‚Ô ‰\Ñ\É<‚û…ú\ã\ì³\é\Ò™\Â\Ó\ì\Éržk¬SŽ±N \ã wŒúU8\Ë/>øa†]u\òp\Zm²¥“Ý´q¯@j>‘š²\ß^€˜>\Ð\Ìp\Î%\Ü(+ `\à\ÛR·«ÍŸO²n\æ7	Œ…4\Ð:”ŒûÇ±)‰<3SZ\ÛpYo Ÿºpý[œ\ç\Ú.v\æÃ—lØ­“€·\ã­	\ÏvH\ÅkƒoqYE¾™jO\Ö\ÙR\öù\àp\õ¯@imcWH“iŸlB\ÙR¶)]bF@ ‚x­wOi\Ñ1[´X\í©s¨\ÂKm{4H\Î¬¬Ž8\â{MO¶·\r\Ñý:}v§{¯%LÚ¯š—GJ\ê£;2ú\Æ$¦”WŽ\Å˜Á\ñ§\ëGM¬¥›•…o<GÌ•Ÿ\ÜW™¦¿ù“t|¦žŒ#\ÈB”\ÛkW¿\Ô<\nV“\Ú=\ážY­–t\×F6¶\Ûm¢\ô\÷“\Å{A}\ò9’~\Ê~B¸\é\âs1«³	u@w¸(K–µ’\é$iD7pBL\0\î\ë\äMJ·g1mŠ\ño/«knÊµ²®\â®\Ê\î…Ò¼u\Ë(›mSL\ñ\÷šwz‡vF…Ii-xGrú:E°°µ¡KIKbp>\÷ŠÀ—E\ÐÍˆ\çˆ\ï¹Ú´\Í=t-»›\ðØ¾V\öbHyH	eÍª n\Øp<sS2ÛµØ˜~\ã9im”‚±¾	§<©2OK-\"H\íJSÀ.<µy\ó¬¸t\r³\ö\ä‘™§ÿ\0/\Ïb\é2ú\õ’\×\ÝmyLH|\ñ[g\nCi\î>\'\ã_:+¹\Þ.q§9r–¹šZPÒœpV2¡žÑ‚ž}\õ_k;\êo×·g -,%´¡¤¯šROü“W´‹6˜‰\à_Xþ~ú¸«\áœzW£fo\î\ì\nÊ¨™MB\Ö8w\Ý\÷\â	KY0ü\Ë,\ñ+\ï\ïZv¥–ÊŽ7ƒ\Ø;ªµ¶\Çy›ý¹‰,ºÃ¾\Ø\È(u²…\Ú\'°\ñ«F\ñ\Ò|o)‹T3-¶\Î\Å}[g\÷xG\n”±\Ý\ì\Úí„‰\ÂeAu\Ü\â¦\ÔR´(vd`üÁ\â¥`i`u\É7Ø—–:†3X\öY½mM\ÔQEj,”QE!QEPoik{º•@K\âcCê…Š\÷JrF;a0\ë½·®im\å½ \â¶Q\\\07J\÷\ÛÙ\ðX:\ÓO\'kÍ¡i8RA¯=\êÊ¹_®´½¿º\Ôü€¯B?ž¥Í¼\öœ|+Í¶][l¹§¯N*‰\÷-\Ý\Ñw¸\î·^Š\ï\è\â\Ø-ºR*Šp\ì±\í.dq\÷‡\èœ\n]\é*~¦\Ü\í½ˆKM©ÁŽº2\âqJˆú£\Ã{û*\Æi´´\Ò@\ÂP<gV–wp¬\ÆU\á¨3¹¡\×\âªn4l‰3ZºÝ£­˜\Ì+s-:’•8±Èy$s\ñ8\ì\ç\ß\Ò\í\ñIC8\ëpu²€<v\ç\ÝI\ó ŸAMZ\ÃTF\Ópwš\è\"<q\ÍG¼þþ•K]c\Üxq«š”n2Ap«˜S€v7Ž\Ìb©}˜\Ü!lQ‡\ÖT\n™²`\ë‡)\ÃI[²\éIº²lTH| ûn¤\'\ê…y’~f²\èn9¹¸B@\\p¥„\'	¯#°s\áNú”À³\è\É,\Éi+ˆ\ÔP\Â\'\Î6¥?R‡G\Zbk¶s?\éI0›˜p¤0\ÚB\ÝBx¼‚S“»—f\rw\0] MM4\Ë°\ð\á\ä¢:U¹	º›Ù [‚\ÐG\Éj\÷•þ_…=hX\ÍX´K2_\÷z\Æ\Õ1\âx‘ý\ÐTBE\ÇR’CR\'’\n‰!x$“Ä¹9«¥{\ÂbZÚ±\Å8S\à)\í¿a xR>\0\ÔX\ì\ËÊºª²\Z6o\ÌøŠ®¡¾‰\÷\ÄÌ¹…->d>„\ñRø\î\Øi\'	Æžµ“oZ\ôÜ‰—\"•^o+KN\à\ä2\Ð\÷º¤~y9®Šl(Ÿrr\í$nj¶´ž\÷H\Î}øŸ\nù\Ò\ô\î¾ÿ\0\Z\'lV7Ù¹gú$|k€Y„•t¯\×6\ìn\ß{{_Ë‚\á\Ð\n’\Ó\ò…»o\ÒRÀJ§\ë8\ê¼\0ÙŽ\ò@¬úEK\é0lPÊ‹q\Z/<\â\ÎT\ë«\æ¥\Õ`g?Š:/°¢\ÛeM\ÉÔƒ*zB\ó\÷[û#\ç“\ç\áU•\õ\Çoº®gVNùSK-ž\á»b~@\Z³5\Èdl\Õ\Ïpú[\ï³\Ó?}\ê\Ñ\Ð-5cÐÍ•\î%h\\\ÇIû§ˆþ\èMVl&n²\ÕI¨¥\éŽ\åGŸR\Ð\ç$\ò\ñ\ó§Î”gû\r‰›$Ð•<\Øa$$g\ÍE#\ãPý7‰{¤·\Ú\"²„\ïYÀBNJ\÷EIÙ¸3‚¢™ÅKYn\ó¶}\ò\õ\ö])3\×`´Ú¡²„mt©´ŽiJRA9\ç’H\ã\Û[:µ\íbu\Ù\Äû\Î+\Ù\Ú\'\îŒ\ê@þ\ZG\Õ\×\Õß¯/\ÏPRXH\Ù±±œ3\Ï\×•j0â´¶‡‚\Ã\r…\Üm\r0\Ðÿ\0©!|2I\ð†^]¸.T2Hh›úžs\÷?H}&\ßº_—¢£	Ø”\'\í»xøý\Ñ\ë\ßM\ð\ìq4®‚žì¶©n\ÄR¤¬€IQJ€$w\ñ\íª\ïEE-Wlm\â\\I®YQ\ÉQH+\ãß’3t¥©ç…ž\n·ÇŒ°e8ž ¹\öQŸ\æ<\rE®È¼«¦…\Øâ£\éž¹ŸT±¢­ŸJ\ê[|E§{I_Z\ö~\êxùœZ°zY½ª±›Tu\írnK§ÿ\0Hs¤\ä\rF\ôA\r\r¦\évyA(@…+’@”~iøR†´¹Hº^Ý¸<…%4•\ÅB¹\õ<v^*þ*/†?\'7´\éþ–^½“oEºa‰m®\÷pe. ,¢*22¼¼w\ç€\ò5·I¡¶ºS¼·\r!’Û™JF[\Ï\÷·S£>Í¥\ôªž\ë0b\ØûDÌŸ™¥N‰ ¼\è¹ß¥}y®”£\Ç\Þ*Yþc\á«lZÕž\ê‡J\Ù\æq\îý#\ïø\ÍXtQE^±EP„QE!QEEQº\çO\È\Ó\÷·m²!>\ñz;¸\ÊR¢wl=\Ä]\ãÖ¯*\Õ&;˜[™m\æV0¦\ÜHRT<A¨H\Ìa;CX\êY1Z\à\í	j×¯¬!6\ì™\Í\Äh\ë{ ¥] p\÷‡ˆ¨›\ïI‘Sÿ\0-§c¹6R\Î\Ô8¦\Ô‚q¹gÃ‡L» 4ËŽoú7g\áC«J~\0\â¥mvM “n·\Çad`­(š¹\Ôm!\Ê\ê\ÝeN&µÇ‘µ¿)CH\èù¯\Ü\â\rV¥;4¨-¦ ”‘\ÉJ\ÇŽÄŽŸ>Z\õþ’¸É¼3|²4u%\Ö7\0­\È9\n\ç\È\åV-\Ý[me¤fkr\ám\Ö\à«\év«þµ™_!ýiŽ­ÊŽq\åyŽ\\8g³>\Ç\æZm†P\Ë(JBBR”Œ\0!Y\×\Þ\é\n\Íoz}\ÎBXŒ\ÐÊ–¯™\'°&¤\ÖX\óK\ÍP\é@m¬Ñ°VÚ´\Å\öÃ«S0\Úš\Ë.¸¦”Ëˆy\n	$“Ã˜\Ïwu#¬4•\êUµ‰\r6&\Ü§\æ†\Ô=\Ü!\Ï4¤d|\ñÆ /\Ý1]e\Ê\öm3¶R¥mmo6]y\ÃÙµ\0\àyq¬Eç¥•¤-1%a\\RvRO’NÊ§\Ø\È&É£¥¥26K_Uet}jzÑ¦Xb[%™+Z\Üu\n\ÆA\'†q\à%\ë\Ý#zŸª$K‡oÆ—\Õ\á\Ä(~\Ï		 ‚|3\ëIÒºF\Ö\Ð\ä.4¹«a\öþ³N\ÄBT=\nkºK\Öo:†™¸]YÚ†ÛŠ…)G¸\02jfŒ–uL:JH§tÀfo\ê½”GŒ\Ó\rŒ!´$w\01Tý¿Kß¬º¥‰K´È—4‚\æ\öTƒ\Ö\'Ž\ÉxŽu\Â\ö \éQˆ\æC\Ñf¥2U\ìH<<€\ÏÊ¡J\Z¸\òº\'ÿ\0®\ß\ô¡Ô…\ö\Ïb5{©Ã€Å¶\ê\äcM9t·\\\×~\Â\']\0\n;½•	þ\Í	=»O{I4¯o\è¾h–Q>\äØ‚T‰ŽT\ð \Èy\ñ\Çe&Ûµ\ö¼ºI\ökl‡e?Œ\ìf\"@\ï<8R’µJ¶ÆŒ™\ä2IˆÛ€Ž5\ÃGÄ…(\ôœ\ñ‡\é\à¦5¶Œ¹›\à‘i\×À(m)m’‘Õ„€¸$v;\Û!L¸Ý…\æ\í\ÆK)(ƒ	J\n-\õœV8o#†p<\Í#i.˜Ú’\ëqµ4v£\ïÀL\Øù\êÿ\0‰\'%#\Ä<ª\ÙJ’´…!AIP\È \äUº\r[³]’¾Ick\r²¾û*\Æ\ãÑ”\Ô\ÝVýž\à\ÓÔ²´T•³žÀG>}\ã…u\ê=¦4£¬m\õ\òYx¨€·\Î\Ò	\ãÃ†x\ê±(¨j›š³úM\ÚI½½|Uo¥lg¬H±O‚\ìJ}OMukŸNx6§ \âqÃ‡mm\é#GL¹<\Í\Ê\Ê\Ð[­´\Zq„\àv”\ç‡\ò\ò«Š5B\Ö\\\ZFQ6µ \r¹n\Ïj¯gE\Ô\Ú\ÓÙ¡\\-\Æ\Íml…\ÉQt)o(v$vv\ã>Ž1Op¢1#1\"6a”!°\n\ßEI­¶j‰ª€0\0\Z7QE$º(¢ŠŠ(¢„\"Š(¡¢Š(B(¨\÷þ•\Éê½›¹ù\×¿Nv“ük>jý_\ñ<ø{a\Åû‡\ÝOQJ\Ë7o¶%zúV´›Ž}\ßl\Ï\ñR.Ó–6Ô¹Z)?\Ø&\Ú\ó\çL\Z‘\ÛÆ¦r\Ü\Ú\Ô \ÛUÕ¥‹w\òý3´yú¾­ý±·\íY\ëq\Ç<ü3^T»•›\ÍÈ»\õý±ý\Ù\ï\ëš\ô”DH\íl·\óH\Ê0\ä®\î‰\ô\ë´{wH©k\éi\í-I’´\î\ê\ÆHBGp\äHÏ¥Szž\Ùz¶]\Õÿ\0!\ñ=J\Ü$:¢®°ƒ\õ¾\Ñ\ÛÃ—p«¢}C2Ë§$½{(gN2¼G”\á;ƒŠWÐ	X\ÎO\Ï>\ËCþ\Ê\Ôv¯ü-\Æ\Þø\ðq\nÿ\0Zž±Ñ¼“š\å®;®nEzn\ëvV\ë±XCo\ïº\ØÝž\Ò	>x\ï§n´\äM¥vš\Ò~r1“%\Ò=\ä \'plw\09\÷œšZ\éwHHB\ã\ß§­qú¶ˆ¤€\"52Œp\Ùßž<¸‘\Ê\Å\×_\÷+Pcÿ\0-‘\Ëÿ\0mU\Ç:\í\0o+ f©=¬®\É\×QgM˜\ò\Ñq’\Z’Ò–J0³„€9\r¤ŒxN3\è\æÜŒ5©„¦Xq-JBF»ŽÔ«\÷‚ˆ\öƒ\à*¦´\îúb\Ý\ÕýolcoŸXš\ôH‹Kzø\áVÂˆ‹RÜ¡\õ~x«%\îH\Ò\Õ\æ3\\¢] \ç*\Ú\ÚzØ‘\ò\Ü#‹\Ïýew\ñÇ\áUCW©l\ë5\Å~KŽ·rmeÒµT\êF\à£ã€¡\ëN1u\îÕšVU¶ù=«T¹1”\ÃÁ\ãµ!Dcrxž8\çJý[,Ö­a+»Æ»\Ü\\R\Ò\Â-ùS,\rª%Å¬\ã\'#–{y\Ô\Z,\×\×w‹-5ih\ö\ÙQ\ï–\öR\ÓR\Ü-\ÊB\0	\ã!x\ñÁÏˆ\æ¦zÔŽÉ\'OKYQŠžº!=\ç\nG$û\Ø\ì©n›T¡–•½R\Ù\Ù\ç»\'åš®º+\ZùƒŠ\öÿ\0\ðýqRo~\÷.lr\ô5ƒ\Ûú•\õX\ë6¹\ï\ì¥wM\Ïw\í=¬%~•‰]_\Ù-\Ü.¿\Ü0\ë/“]ªƒuû_¨?­u7\ô\ça_\ñm¥c\Ó8ÿ\0…þB\ê\ÃKo\Ü\Ï\Ó7û6?J‘o~\Ä\õ›w\ãŽ\ÞU§ú\ß\ÚGˆ²]\ìÃ¼•QW¨\"Š(¡ÿ\Ù','100000','2026-06-19 00:00:00');
/*!40000 ALTER TABLE `empresa` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `entrada_inventario`
--

DROP TABLE IF EXISTS `entrada_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `entrada_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `numero_documento` varchar(20) DEFAULT NULL,
  `tipo_documento` int DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `fecha_actualizacion` timestamp NULL DEFAULT NULL,
  `comentario` text CHARACTER SET latin1 COLLATE latin1_swedish_ci,
  `fecha_contabilizacion` timestamp NULL DEFAULT NULL,
  `moneda` int DEFAULT NULL,
  `nombre_moneda` varchar(100) DEFAULT NULL,
  `anulada` bit(1) DEFAULT NULL,
  `fecha_anulada` timestamp NULL DEFAULT NULL,
  `usuario` int DEFAULT NULL,
  `nombre_usuario` varchar(80) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `anulada_por` varchar(80) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_ent_inv_usuario` (`usuario`),
  KEY `fk_ent_inv_sec_doc` (`secuencia_documento`),
  KEY `fk_ent_inv_tipo_doc` (`tipo_documento`),
  CONSTRAINT `fk_ent_inv_sec_doc` FOREIGN KEY (`secuencia_documento`) REFERENCES `secuencia_documento` (`codigo`),
  CONSTRAINT `fk_ent_inv_usuario` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=98 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `entrada_inventario`
--

LOCK TABLES `entrada_inventario` WRITE;
/*!40000 ALTER TABLE `entrada_inventario` DISABLE KEYS */;
INSERT INTO `entrada_inventario` VALUES (1,'REC-2',9,NULL,'2026-11-17','2026-11-17 14:09:47','2026-11-17 14:09:47','Entrada por Recepcion de Mercancia #2. prueba','2026-11-17 14:09:47',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(2,'AJ-1',3,NULL,'2026-11-17','2026-11-17 14:10:41','2026-11-17 14:10:41','Entrada por Traslado de Mercancia #1. ','2026-11-17 14:10:41',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(3,'AJ-1',3,NULL,'2026-11-17','2026-11-17 14:13:53','2026-11-17 14:13:53','Entrada por Ajuste de Inventario #1. aumento','2026-11-17 14:13:53',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(4,'AJ-2',3,NULL,'2026-11-17','2026-11-17 14:15:55','2026-11-17 14:15:55','Entrada por Traslado de Mercancia #2. ','2026-11-17 14:15:55',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(5,'REC-3',9,NULL,'2026-11-17','2026-11-17 14:18:02','2026-11-17 14:18:02','Entrada por Recepcion de Mercancia #3. cafe','2026-11-17 14:18:02',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(6,'AJ-3',3,NULL,'2026-11-17','2026-11-17 14:19:10','2026-11-17 14:19:10','Entrada por Traslado de Mercancia #3. cafe','2026-11-17 14:19:10',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(7,'REC-4',9,NULL,'2026-11-17','2026-11-17 15:44:19','2026-11-17 15:44:19','Entrada por Recepcion de Mercancia #4. compra a credito','2026-11-17 15:44:19',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(36,'AN-11',6,NULL,'2026-11-19','2026-11-19 19:07:45','2026-11-19 19:07:45','Entrada por anulacion de venta #11. ','2026-11-19 19:07:45',1,'DOP',_binary '\0',NULL,NULL,'Administrador',NULL),(65,'AJ-18',3,NULL,'2026-11-19','2026-11-19 21:00:15','2026-11-19 21:00:15','Entrada por Ajuste de Inventario #18. aumento','2026-11-19 21:00:15',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(66,'AJ-19',3,NULL,'2026-11-20','2026-11-20 12:14:16','2026-11-20 12:14:16','Entrada por Ajuste de Inventario #19. aumento','2026-11-20 12:14:16',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(67,'TR-4',4,NULL,'2026-11-20','2026-11-20 12:17:36','2026-11-20 12:17:36','Entrada por Traslado de Mercancia #4. ','2026-11-20 12:17:36',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(68,'REC-21',9,NULL,'2026-11-20','2026-11-20 12:26:55','2026-11-20 12:26:55','Entrada por Recepcion de Mercancia #21. 13241','2026-11-20 12:26:55',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(69,'AN-34',6,NULL,'2026-11-20','2026-11-20 12:40:00','2026-11-20 12:40:00','Entrada por anulacion de venta #34. ','2026-11-20 12:40:00',1,'DOP',_binary '\0',NULL,NULL,'Administrador',NULL),(70,NULL,NULL,NULL,'2026-11-20','2026-11-20 20:44:58','2026-11-20 20:44:58','aumento',NULL,NULL,NULL,NULL,NULL,NULL,'Administrador',NULL),(71,'TR-5',4,NULL,'2026-11-23','2026-11-23 18:54:12','2026-11-23 18:54:12','Entrada por Traslado de Mercancia #5. ','2026-11-23 18:54:12',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(72,'TR-6',4,NULL,'2026-11-23','2026-11-23 18:54:46','2026-11-23 18:54:46','Entrada por Traslado de Mercancia #6. ','2026-11-23 18:54:46',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(73,'REC-22',9,NULL,'2026-11-23','2026-11-23 20:29:43','2026-11-23 20:29:43','Entrada por Recepcion de Mercancia #22. compra yuca','2026-11-23 20:29:43',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(74,'REC-25',9,NULL,'2026-11-23','2026-11-23 20:49:39','2026-11-23 20:49:39','Entrada por Recepcion de Mercancia #25. CONTADO','2026-11-23 20:49:39',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(75,'TR-7',4,NULL,'2026-11-23','2026-11-23 20:51:34','2026-11-23 20:51:34','Entrada por Traslado de Mercancia #7. ','2026-11-23 20:51:34',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(76,'AJ-20',3,NULL,'2026-11-25','2026-11-25 15:40:54','2026-11-25 15:40:54','Entrada por Ajuste de Inventario #20. Conteo cÃ­clico #1 (sobrante)','2026-11-25 15:40:54',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(77,'TR-8',4,NULL,'2026-11-25','2026-11-25 21:24:05','2026-11-25 21:24:05','Entrada por Traslado de Mercancia #8. ','2026-11-25 21:24:05',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(78,'TR-9',4,NULL,'2026-11-26','2026-11-26 18:16:29','2026-11-26 18:16:29','Entrada por Traslado de Mercancia #9. ReposiciÃ³n del mostrador','2026-11-26 18:16:29',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(79,'ANU-MER-1',1,NULL,'2026-11-27','2026-11-27 19:19:14','2026-11-27 19:19:14','Reverso por anulaciÃ³n de la merma #1. error en el proceso','2026-11-27 19:19:14',1,'DOP',_binary '\0',NULL,NULL,'ADMIN',NULL),(80,'TR-10',4,NULL,'2026-11-27','2026-11-27 19:49:04','2026-11-27 19:49:04','Entrada por Traslado de Mercancia #10. ','2026-11-27 19:49:04',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(81,'AJ-24',3,NULL,'2026-11-27','2026-11-27 19:59:42','2026-11-27 19:59:42','Entrada por Ajuste de Inventario #24. aumento de 2','2026-11-27 19:59:42',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(82,'REC-26',9,NULL,'2026-12-01','2026-12-01 21:04:37','2026-12-01 21:04:37','Entrada por Recepcion de Mercancia #26. compra','2026-12-01 21:04:37',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(83,'TR-11',4,NULL,'2026-12-01','2026-12-01 21:05:01','2026-12-01 21:05:01','Entrada por Traslado de Mercancia #11. ','2026-12-01 21:05:01',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(84,'REC-27',9,NULL,'2026-12-02','2026-12-02 21:54:12','2026-12-02 21:54:12','Entrada por Recepcion de Mercancia #27. envase','2026-12-02 21:54:12',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(85,'REC-28',9,NULL,'2026-12-02','2026-12-02 21:56:04','2026-12-02 21:56:04','Entrada por Recepcion de Mercancia #28. qqweqeq','2026-12-02 21:56:04',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(86,'REC-29',9,NULL,'2026-12-03','2026-12-03 12:18:04','2026-12-03 12:18:04','Entrada por Recepcion de Mercancia #29. prueba','2026-12-03 12:18:04',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(87,'REC-30',9,NULL,'2026-12-03','2026-12-03 12:21:47','2026-12-03 12:21:47','Entrada por Recepcion de Mercancia #30. ewrw','2026-12-03 12:21:47',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(88,'TR-12',4,NULL,'2026-12-03','2026-12-03 15:28:48','2026-12-03 15:28:48','Entrada por Traslado de Mercancia #12. rwere','2026-12-03 15:28:48',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(89,'TR-13',4,NULL,'2026-12-03','2026-12-03 15:32:44','2026-12-03 15:32:44','Entrada por Traslado de Mercancia #13. ','2026-12-03 15:32:44',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(90,'AN-101',6,NULL,'2026-12-03','2026-12-03 17:56:54','2026-12-03 17:56:54','Entrada por anulacion de venta #101. ','2026-12-03 17:56:54',1,'DOP',_binary '\0',NULL,NULL,'Administrador',NULL),(91,'REC-32',9,NULL,'2026-12-03','2026-12-03 18:31:06','2026-12-03 18:31:06','Entrada por Recepcion de Mercancia #32. presidente','2026-12-03 18:31:06',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(92,'TR-14',4,NULL,'2026-12-03','2026-12-03 18:31:32','2026-12-03 18:31:32','Entrada por Traslado de Mercancia #14. ','2026-12-03 18:31:32',1,'DOP',_binary '\0',NULL,NULL,NULL,NULL),(93,'AN-102',6,NULL,'2026-12-03','2026-12-03 20:54:38','2026-12-03 20:54:38','Entrada por anulacion de venta #102. ','2026-12-03 20:54:38',1,'DOP',_binary '\0',NULL,NULL,'Administrador',NULL),(94,'AN-114',6,NULL,'2026-12-04','2026-12-04 12:52:25','2026-12-04 12:52:25','Entrada por anulacion de venta #114. ','2026-12-04 12:52:25',1,'DOP',_binary '\0',NULL,NULL,'Cajero',NULL),(95,'FACT-5',7,NULL,'2026-12-04','2026-12-04 12:56:54','2026-12-04 12:56:54','DevoluciÃ³n Total de Factura #5. Motivo: devolucion total','2026-12-04 12:56:54',1,'DOP',_binary '\0',NULL,NULL,'NINO ALMONTE',NULL),(96,NULL,NULL,NULL,'2026-12-04','2026-12-04 12:59:25','2026-12-04 12:59:25','aumento',NULL,NULL,NULL,NULL,NULL,NULL,'admin',NULL),(97,'AJ-25',3,NULL,'2026-12-04','2026-12-04 13:00:25','2026-12-04 13:00:25','Entrada por Ajuste de Inventario #25. aumento','2026-12-04 13:00:25',1,'DOP',_binary '\0',NULL,NULL,'admin',NULL);
/*!40000 ALTER TABLE `entrada_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `envase`
--

DROP TABLE IF EXISTS `envase`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `envase` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(60) NOT NULL,
  `deposito` decimal(12,2) NOT NULL DEFAULT '0.00',
  `existencia_vacios` int NOT NULL DEFAULT '0',
  `estado` tinyint(1) NOT NULL DEFAULT '1',
  `unidades_por_caja` int NOT NULL DEFAULT '1',
  `articulo_deposito` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_envase_nombre` (`nombre`),
  KEY `fk_envase_articulo_deposito` (`articulo_deposito`),
  CONSTRAINT `fk_envase_articulo_deposito` FOREIGN KEY (`articulo_deposito`) REFERENCES `articulo` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `envase`
--

LOCK TABLES `envase` WRITE;
/*!40000 ALTER TABLE `envase` DISABLE KEYS */;
INSERT INTO `envase` VALUES (1,'Casco de cerveza',300.00,14,1,12,45),(2,'GarrafÃ³n de agua',150.00,0,1,1,46);
/*!40000 ALTER TABLE `envase` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `envase_fiado`
--

DROP TABLE IF EXISTS `envase_fiado`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `envase_fiado` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `cliente` int NOT NULL,
  `envase` int NOT NULL,
  `fecha` datetime NOT NULL,
  `cantidad` int NOT NULL,
  `saldo` int NOT NULL,
  `factura` int DEFAULT NULL,
  `comentario` varchar(200) DEFAULT NULL,
  `usuario` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_envase_fiado_cliente` (`cliente`,`envase`),
  KEY `idx_envase_fiado_factura` (`factura`),
  KEY `fk_envase_fiado_envase` (`envase`),
  CONSTRAINT `fk_envase_fiado_cliente` FOREIGN KEY (`cliente`) REFERENCES `cliente` (`codigo`),
  CONSTRAINT `fk_envase_fiado_envase` FOREIGN KEY (`envase`) REFERENCES `envase` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `envase_fiado`
--

LOCK TABLES `envase_fiado` WRITE;
/*!40000 ALTER TABLE `envase_fiado` DISABLE KEYS */;
INSERT INTO `envase_fiado` VALUES (1,14,1,'2026-12-03 11:30:24',2,2,101,'Venta #101','Administrador'),(2,14,1,'2026-12-03 11:37:41',-1,1,NULL,'DevolviÃ³ 1','Administrador'),(3,14,1,'2026-12-03 13:56:54',-1,0,101,'AnulaciÃ³n de la venta #101','Administrador');
/*!40000 ALTER TABLE `envase_fiado` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `estado_documento`
--

DROP TABLE IF EXISTS `estado_documento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `estado_documento` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(50) NOT NULL,
  `nombre_modulo` varchar(30) NOT NULL,
  `color_badge` varchar(20) DEFAULT 'primary',
  `modulo` int DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `estado_documento`
--

LOCK TABLES `estado_documento` WRITE;
/*!40000 ALTER TABLE `estado_documento` DISABLE KEYS */;
INSERT INTO `estado_documento` VALUES (1,'Pendiente','ORDEN_COMPRA','warning',2),(2,'Recibido Parcial','ORDEN_COMPRA','contrast',2),(3,'Completada','ORDEN_COMPRA','success',2),(4,'Anulada','ORDEN_COMPRA','error',2),(5,'Procesado','RECEPCION','success',2);
/*!40000 ALTER TABLE `estado_documento` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `estado_factura`
--

DROP TABLE IF EXISTS `estado_factura`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `estado_factura` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(10) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `estado_factura`
--

LOCK TABLES `estado_factura` WRITE;
/*!40000 ALTER TABLE `estado_factura` DISABLE KEYS */;
INSERT INTO `estado_factura` VALUES (1,'PENDIENTE'),(2,'PAGADA');
/*!40000 ALTER TABLE `estado_factura` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `factura_de_compra`
--

DROP TABLE IF EXISTS `factura_de_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `factura_de_compra` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date DEFAULT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `recepcion_mercancia` int DEFAULT NULL,
  `ncf` varchar(25) DEFAULT NULL,
  `numero_factura` varchar(25) DEFAULT NULL,
  `orden_compra` int DEFAULT NULL,
  `condicion_pago` int DEFAULT NULL,
  `tipo_compra` int NOT NULL,
  `proveedor` int DEFAULT NULL,
  `nombre_proveedor` varchar(120) DEFAULT NULL,
  `concepto` text,
  `usuario` int DEFAULT NULL,
  `nombre_usaurio` varchar(85) DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `total_itbis` decimal(12,2) NOT NULL,
  `total_isr` decimal(12,2) NOT NULL,
  `otros_impuesto` decimal(12,2) DEFAULT NULL,
  `total_impuesto` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `total_a_pagar` decimal(12,2) DEFAULT NULL,
  `total_pagado` decimal(12,2) DEFAULT NULL,
  `total_pendiente` decimal(12,2) DEFAULT NULL,
  `anulada` bit(1) DEFAULT NULL,
  `fecha_anulada` datetime DEFAULT NULL,
  `numero` varchar(25) DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `estado` int DEFAULT NULL,
  `nombre_estado` varchar(10) DEFAULT NULL,
  `fecha_actualizacion` datetime DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_factura_suplidor` (`proveedor`) USING BTREE,
  KEY `fk_factura_proveedor_usuario` (`usuario`) USING BTREE,
  KEY `fk_factura_suplidor_tipo_compra` (`tipo_compra`) USING BTREE,
  KEY `fk_factura_comp_estado_idx` (`estado`),
  KEY `fk_factura_comp_recepcion_idx` (`recepcion_mercancia`),
  KEY `fk_factura_comp_cond_pago_idx` (`condicion_pago`),
  CONSTRAINT `fk_factura_comp_cond_pago` FOREIGN KEY (`condicion_pago`) REFERENCES `condicion_pago` (`codigo`),
  CONSTRAINT `fk_factura_comp_estado` FOREIGN KEY (`estado`) REFERENCES `estado_factura` (`codigo`),
  CONSTRAINT `fk_factura_comp_recepcion` FOREIGN KEY (`recepcion_mercancia`) REFERENCES `recepcion_mercancia` (`codigo`),
  CONSTRAINT `fk_factura_proveedor` FOREIGN KEY (`proveedor`) REFERENCES `proveedor` (`codigo`),
  CONSTRAINT `fk_factura_proveedor_usuario` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`),
  CONSTRAINT `fk_factura_suplidor_tipo_compra` FOREIGN KEY (`tipo_compra`) REFERENCES `tipo_compra` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=66 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `factura_de_compra`
--

LOCK TABLES `factura_de_compra` WRITE;
/*!40000 ALTER TABLE `factura_de_compra` DISABLE KEYS */;
INSERT INTO `factura_de_compra` VALUES (2,'2026-11-17','2026-11-17',2,'20261117','REC-INF-1794924586551',NULL,1,2,10,'TeÃ³filo Antonio RodrÃ­guez','Factura por recepcion de inv no.2',1,'Admin',500.00,90.00,0.00,NULL,NULL,590.00,NULL,590.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-11-17 10:09:47'),(3,'2026-11-17','2026-11-17',3,'202611171','202611171',NULL,1,1,385,'MAXIMILIANO ALMONTE RODRIGUEZ','Factura por recepcion de inv no.3',1,'Admin',6000.00,1080.00,0.00,NULL,NULL,7080.00,NULL,7080.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-11-17 10:18:02'),(4,'2026-11-17','2026-11-17',4,'2021','REC-INF-1794930259358',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.4',1,'Admin',150.00,27.00,0.00,NULL,NULL,177.00,NULL,177.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-11-17 11:44:19'),(5,'2026-11-17',NULL,NULL,'','5214',NULL,1,1,10,'TeÃ³filo Antonio RodrÃ­guez','compra',1,'Admin',150.00,0.00,0.00,NULL,NULL,150.00,NULL,0.00,150.00,_binary '\0',NULL,NULL,NULL,1,'PENDIENTE','2026-12-04 14:21:30'),(54,'2026-11-20','2026-11-20',21,'5210','REC-INF-1795177615334',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.21',1,'Admin',500.00,0.00,0.00,NULL,NULL,500.00,NULL,500.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-11-20 08:26:55'),(55,'2026-11-23','2026-11-23',22,'20261123','REC-INF-1795465783409',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.22',1,'Admin',1250.00,0.00,0.00,NULL,NULL,1250.00,NULL,1250.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-11-23 16:29:43'),(58,'2026-11-23','2026-11-23',25,'4214','REC-INF-1795466978543',NULL,1,2,9,'Clarisol TinÃ©o','Factura por recepcion de inv no.25',1,'Admin',2000.00,360.00,0.00,NULL,NULL,2360.00,NULL,2360.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-11-23 16:49:39'),(59,'2026-12-01','2026-12-01',26,'2142','2142',NULL,1,1,385,'MAXIMILIANO ALMONTE RODRIGUEZ','Factura por recepcion de inv no.26',1,'Admin',2640.00,475.20,0.00,NULL,NULL,3115.20,NULL,3115.20,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-12-01 17:04:37'),(60,'2026-12-02','2026-12-02',27,'632','REC-INF-1796248451721',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.27',1,'Admin',275.00,49.50,0.00,NULL,NULL,324.50,NULL,324.50,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-12-02 17:54:12'),(61,'2026-12-02','2026-12-02',28,'423','REC-INF-1796248563686',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.28',1,'Admin',165.00,29.70,0.00,NULL,NULL,194.70,NULL,194.70,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-12-02 17:56:04'),(62,'2026-12-03','2026-12-03',29,'3621','REC-INF-1796300283504',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.29',1,'Admin',3300.00,594.00,0.00,NULL,NULL,3894.00,NULL,3894.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-12-03 08:18:04'),(63,'2026-12-03','2026-12-03',30,'542','REC-INF-1796300507268',NULL,1,2,9,'Clarisol TinÃ©o','Factura por recepcion de inv no.30',1,'Admin',1000.00,180.00,0.00,NULL,NULL,1180.00,NULL,1180.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-12-03 08:21:47'),(65,'2026-12-03','2026-12-03',32,'621','REC-INF-1796322666394',NULL,1,2,8,'Samuel GrullÃ³n','Factura por recepcion de inv no.32',1,'Admin',13200.00,2376.00,0.00,NULL,NULL,15576.00,NULL,15576.00,0.00,_binary '\0',NULL,NULL,NULL,2,'PAGADA','2026-12-03 14:31:06');
/*!40000 ALTER TABLE `factura_de_compra` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `factura_de_venta`
--

DROP TABLE IF EXISTS `factura_de_venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `factura_de_venta` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `numero_documento` int DEFAULT NULL,
  `estado_factura` int DEFAULT NULL,
  `tipo_venta` int DEFAULT NULL,
  `tipo_documento` int DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `tipo_ncf` int DEFAULT NULL,
  `ncf` varchar(25) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `cliente` int DEFAULT NULL,
  `nombre_cliente` varchar(200) DEFAULT NULL,
  `delivery` int DEFAULT NULL,
  `nombre_delivery` varchar(60) DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL,
  `fecha_actualizacion` timestamp NULL DEFAULT NULL,
  `comentario` text CHARACTER SET latin1 COLLATE latin1_swedish_ci,
  `anulada` bit(1) DEFAULT NULL,
  `fecha_anulada` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `usuario` int DEFAULT NULL,
  `nombre_usuario` varchar(80) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `anulada_por` varchar(80) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `total_descuento` decimal(12,2) DEFAULT NULL,
  `porciento_descuento` decimal(12,2) DEFAULT NULL,
  `total_itbis` decimal(12,2) DEFAULT NULL,
  `porciento_itbis` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `total_pagado` decimal(12,2) DEFAULT NULL,
  `total_pendiente` decimal(12,2) DEFAULT NULL,
  `total_devuelto` decimal(12,2) NOT NULL DEFAULT '0.00',
  `direccion` varchar(150) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_fact_venta_idx` (`cliente`),
  KEY `fk_factura_estado_idx` (`estado_factura`),
  KEY `fk_factura_tipo_vanta_idx` (`tipo_venta`),
  KEY `fk_factura_delivery_idx` (`delivery`),
  CONSTRAINT `fk_fact_venta_cliente` FOREIGN KEY (`cliente`) REFERENCES `cliente` (`codigo`),
  CONSTRAINT `fk_factura_delivery` FOREIGN KEY (`delivery`) REFERENCES `delivery` (`codigo`),
  CONSTRAINT `fk_factura_estado` FOREIGN KEY (`estado_factura`) REFERENCES `estado_factura` (`codigo`),
  CONSTRAINT `fk_factura_tipo_vanta` FOREIGN KEY (`tipo_venta`) REFERENCES `tipo_venta` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=119 DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `factura_de_venta`
--

LOCK TABLES `factura_de_venta` WRITE;
/*!40000 ALTER TABLE `factura_de_venta` DISABLE KEYS */;
INSERT INTO `factura_de_venta` VALUES (1,NULL,2,1,NULL,NULL,NULL,NULL,13,'20-31',1,'RAMON ALMONTE','2026-11-17','2026-11-17 14:11:15','2026-11-17 14:22:35',NULL,_binary '\0',NULL,1,'Administrador',NULL,70.00,0.00,0.00,0.00,0.00,70.00,70.00,0.00,0.00,'20-31'),(2,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-17','2026-11-17 14:16:22','2026-11-17 14:16:22',NULL,_binary '\0',NULL,1,'Administrador',NULL,70.00,0.00,0.00,0.00,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(3,NULL,2,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-17','2026-11-17 14:19:44','2026-11-17 14:25:13',NULL,_binary '\0',NULL,1,'Administrador',NULL,250.00,0.00,0.00,0.00,0.00,250.00,250.00,0.00,0.00,'Las colinas santiago  c/29 #5'),(4,NULL,2,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-17','2026-11-17 15:43:07','2026-12-04 12:55:15',NULL,_binary '\0',NULL,1,'Administrador',NULL,88.98,0.00,0.00,16.02,0.00,105.00,105.00,0.00,0.00,'Las colinas santiago  c/29 #5'),(5,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-17','2026-11-17 18:32:11','2026-12-04 12:56:54',NULL,_binary '','2026-12-04 12:56:54',1,'Administrador',NULL,105.00,0.00,0.00,0.00,0.00,105.00,0.00,0.00,105.00,'Las colinas santiago  c/29 #5'),(6,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-17','2026-11-17 21:53:19','2026-11-17 21:53:19',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'EMPRESA'),(7,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-18','2026-11-18 19:12:34','2026-11-18 19:12:34',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'EMPRESA'),(8,NULL,2,1,NULL,NULL,NULL,NULL,13,'24-10',1,'RAMON ALMONTE','2026-11-18','2026-11-18 19:19:40','2026-11-18 19:21:05',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'24-10'),(9,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-19','2026-11-19 18:39:50','2026-11-19 18:39:50',NULL,_binary '\0',NULL,1,'Administrador',NULL,271.18,0.00,0.00,48.82,0.00,320.00,320.00,0.00,0.00,'EMPRESA'),(10,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',3,'carlos rodriguez','2026-11-19','2026-11-19 18:40:39','2026-11-19 18:40:39',NULL,_binary '\0',NULL,1,'Administrador',NULL,350.00,0.00,0.00,0.00,0.00,350.00,0.00,350.00,0.00,'29-10'),(11,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-19','2026-11-19 19:06:35','2026-11-19 19:07:45',NULL,_binary '','2026-11-19 19:07:45',1,'Administrador',NULL,246.86,0.00,0.00,38.14,0.00,285.00,285.00,0.00,0.00,'EMPRESA'),(21,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-19','2026-11-19 20:58:13','2026-11-19 20:58:13',NULL,_binary '\0',NULL,1,'Administrador',NULL,70.00,0.00,0.00,0.00,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(22,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-19','2026-11-19 21:05:30','2026-11-19 21:05:30',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,0.00,35.00,0.00,'Las colinas santiago  c/29 #5'),(27,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-19','2026-11-19 21:21:04','2026-11-19 21:21:04',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'EMPRESA'),(28,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-19','2026-11-19 21:25:48','2026-11-19 21:25:48',NULL,_binary '\0',NULL,1,'Administrador',NULL,105.00,0.00,0.00,0.00,0.00,105.00,0.00,105.00,0.00,'Las colinas santiago  c/29 #5'),(29,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-19','2026-11-19 21:47:36','2026-11-19 21:47:36',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(32,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',1,'RAMON ALMONTE','2026-11-20','2026-11-20 12:18:52','2026-11-20 12:18:52',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,0.00,70.00,0.00,'14-10'),(33,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-20','2026-11-20 12:39:08','2026-11-20 12:39:08',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(34,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-20','2026-11-20 12:39:43','2026-11-20 12:40:00',NULL,_binary '','2026-11-20 12:40:00',1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(35,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-20','2026-11-20 12:47:52','2026-11-20 12:47:52',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,0.00,70.00,0.00,'Las colinas santiago  c/29 #5'),(36,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-20','2026-11-20 14:21:07','2026-11-20 14:21:07',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(38,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-20','2026-11-20 14:35:53','2026-11-20 14:35:53',NULL,_binary '\0',NULL,1,'Administrador',NULL,105.00,0.00,0.00,0.00,0.00,105.00,0.00,105.00,0.00,'Las colinas santiago  c/29 #5'),(39,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-20','2026-11-20 14:36:22','2026-11-20 14:36:22',NULL,_binary '\0',NULL,1,'Administrador',NULL,118.64,0.00,0.00,21.36,0.00,140.00,0.00,140.00,0.00,'Las colinas santiago  c/29 #5'),(40,NULL,2,1,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',3,'carlos rodriguez','2026-11-20','2026-11-20 14:53:10','2026-11-23 14:28:12',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'LAS COLINAS SANTIAGO  C/29 #5'),(41,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-20','2026-11-20 15:02:01','2026-11-20 15:02:01',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(42,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-10',1,'RAMON ALMONTE','2026-11-20','2026-11-20 18:03:33','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'29-10'),(44,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-5',1,'RAMON ALMONTE','2026-11-20','2026-11-20 18:16:04','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'29-5'),(47,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-10',1,'RAMON ALMONTE','2026-11-20','2026-11-20 18:23:24','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'29-10'),(48,NULL,1,1,NULL,NULL,NULL,NULL,13,'10-20',3,'carlos rodriguez','2026-11-20','2026-11-20 18:24:34','2026-11-20 18:24:34',NULL,_binary '\0',NULL,1,'Administrador',NULL,70.00,0.00,0.00,0.00,0.00,70.00,0.00,70.00,0.00,'10-20'),(49,NULL,2,1,NULL,NULL,NULL,NULL,13,'12-3',1,'RAMON ALMONTE','2026-11-20','2026-11-20 18:28:49','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'12-3'),(50,NULL,2,1,NULL,NULL,NULL,NULL,13,'13-8',1,'RAMON ALMONTE','2026-11-20','2026-11-20 18:29:44','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'13-8'),(51,NULL,2,1,NULL,NULL,NULL,NULL,13,'Venta 1',2,'JOSE CARRAZCO','2026-11-20','2026-11-20 18:55:22','2026-12-03 18:41:47',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,NULL),(52,NULL,1,1,NULL,NULL,NULL,NULL,13,'Venta 1',3,'carlos rodriguez','2026-11-20','2026-11-20 18:56:47','2026-11-20 18:56:47',NULL,_binary '\0',NULL,1,'Administrador',NULL,211.86,0.00,0.00,38.14,0.00,250.00,0.00,250.00,0.00,NULL),(53,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-5',1,'RAMON ALMONTE','2026-11-20','2026-11-20 19:44:22','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'29-5'),(54,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-8',2,'JOSE CARRAZCO','2026-11-20','2026-11-20 19:45:10','2026-12-03 18:41:47',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'29-8'),(55,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-3',1,'RAMON ALMONTE','2026-11-20','2026-11-20 19:45:31','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'29-3'),(56,NULL,1,1,NULL,NULL,NULL,NULL,13,'13-4',3,'carlos rodriguez','2026-11-20','2026-11-20 19:45:55','2026-11-20 19:45:55',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,0.00,35.00,0.00,'13-4'),(57,NULL,2,1,NULL,NULL,NULL,NULL,13,'25-3',1,'RAMON ALMONTE','2026-11-20','2026-11-20 19:47:00','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'25-3'),(58,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-8',1,'RAMON ALMONTE','2026-11-20','2026-11-20 19:54:46','2026-11-23 14:27:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'29-8'),(59,NULL,1,1,NULL,NULL,NULL,NULL,13,'21-10',4,'YONDY ESTRELLA','2026-11-20','2026-11-20 19:55:18','2026-11-20 19:55:18',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,0.00,35.00,0.00,'21-10'),(60,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',2,'JOSE CARRAZCO','2026-11-20','2026-11-20 19:56:08','2026-11-20 19:56:08',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,0.00,35.00,0.00,'29-5'),(61,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-20','2026-11-20 19:58:36','2026-11-20 19:58:36',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'EMPRESA'),(62,NULL,1,1,NULL,NULL,NULL,NULL,13,'14-20',3,'carlos rodriguez','2026-11-20','2026-11-20 19:59:27','2026-11-20 19:59:27',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,0.00,35.00,0.00,'14-20'),(63,NULL,2,1,NULL,NULL,NULL,NULL,13,'13-10',2,'JOSE CARRAZCO','2026-11-20','2026-11-20 20:08:25','2026-12-03 18:41:47',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'13-10'),(66,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-20','2026-11-20 20:45:19','2026-11-20 20:45:19',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(67,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-20','2026-11-20 20:50:21','2026-11-20 20:50:21',NULL,_binary '\0',NULL,1,'Administrador',NULL,118.64,0.00,0.00,21.36,0.00,140.00,0.00,140.00,0.00,'Las colinas santiago  c/29 #5'),(70,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 14:08:22','2026-11-23 14:08:22',NULL,_binary '\0',NULL,1,'Administrador',NULL,118.64,0.00,0.00,21.36,0.00,140.00,140.00,0.00,0.00,'EMPRESA'),(71,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',2,'JOSE CARRAZCO','2026-11-23','2026-11-23 14:25:51','2026-11-23 14:25:51',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,0.00,70.00,0.00,'29-10'),(72,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-10',1,'RAMON ALMONTE','2026-11-23','2026-11-23 15:36:17','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'29-10'),(73,NULL,2,1,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',1,'RAMON ALMONTE','2026-11-23','2026-11-23 17:17:24','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'Las colinas santiago c/29 #5'),(74,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 17:27:50','2026-11-23 17:27:50',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(75,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 17:28:21','2026-11-23 17:28:21',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(76,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 17:40:14','2026-11-23 17:40:14',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(77,NULL,2,1,NULL,NULL,NULL,NULL,13,'23-10',1,'RAMON ALMONTE','2026-11-23','2026-11-23 17:40:49','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,118.64,0.00,0.00,21.36,0.00,140.00,140.00,0.00,0.00,'23-10'),(79,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',1,'RAMON ALMONTE','2026-11-23','2026-11-23 18:55:23','2026-11-23 18:55:23',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,0.00,70.00,0.00,'12-4'),(80,NULL,2,1,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',2,'JOSE CARRAZCO','2026-11-23','2026-11-23 20:36:24','2026-12-03 18:41:47',NULL,_binary '\0',NULL,1,'Administrador',NULL,105.00,0.00,0.00,0.00,0.00,105.00,105.00,0.00,0.00,'Las colinas santiago c/29 #5'),(84,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 20:52:57','2026-11-23 20:52:57',NULL,_binary '\0',NULL,1,'Administrador',NULL,50.85,0.00,0.00,9.15,0.00,60.00,60.00,0.00,0.00,'EMPRESA'),(85,NULL,2,1,NULL,NULL,NULL,NULL,13,'14-30',1,'RAMON ALMONTE','2026-11-23','2026-11-23 21:04:57','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,25.42,0.00,0.00,4.58,0.00,30.00,30.00,0.00,0.00,'14-30'),(86,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 21:36:36','2026-11-23 21:36:36',NULL,_binary '\0',NULL,1,'Administrador',NULL,70.00,0.00,0.00,0.00,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(87,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 21:37:24','2026-11-23 21:37:24',NULL,_binary '\0',NULL,1,'Administrador',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'EMPRESA'),(88,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-23','2026-11-23 21:43:54','2026-11-23 21:43:54',NULL,_binary '\0',NULL,1,'Administrador',NULL,12.71,0.00,0.00,2.29,0.00,15.00,15.00,0.00,0.00,'EMPRESA'),(89,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-24','2026-11-24 18:01:48','2026-11-24 18:01:48',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(90,NULL,2,1,NULL,NULL,NULL,NULL,13,'29-10',1,'RAMON ALMONTE','2026-11-24','2026-11-24 18:02:33','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,127.12,0.00,0.00,22.88,0.00,150.00,150.00,0.00,0.00,'29-10'),(91,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-11-24','2026-11-24 18:04:54','2026-11-24 18:04:54',NULL,_binary '\0',NULL,1,'Administrador',NULL,12.71,0.00,0.00,2.29,0.00,15.00,0.00,15.00,0.00,'Las colinas santiago  c/29 #5'),(92,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',2,'JOSE CARRAZCO','2026-11-24','2026-11-24 18:05:21','2026-11-24 18:05:21',NULL,_binary '\0',NULL,1,'Administrador',NULL,59.32,0.00,0.00,10.68,0.00,70.00,0.00,70.00,0.00,'14-30'),(93,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-25','2026-11-25 16:44:19','2026-11-25 16:44:19',NULL,_binary '\0',NULL,1,'Administrador',NULL,237.29,0.00,0.00,42.71,0.00,280.00,280.00,0.00,0.00,'EMPRESA'),(94,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-26','2026-11-26 19:47:43','2026-11-26 19:47:43',NULL,_binary '\0',NULL,1,'Administrador',NULL,847.46,0.00,0.00,152.54,0.00,1000.00,1000.00,0.00,0.00,'EMPRESA'),(95,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-11-26','2026-11-26 19:49:07','2026-11-26 19:49:07',NULL,_binary '\0',NULL,1,'Administrador',NULL,254.24,0.00,0.00,45.76,0.00,300.00,300.00,0.00,0.00,'EMPRESA'),(97,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-01','2026-12-01 21:07:37','2026-12-01 21:07:37',NULL,_binary '\0',NULL,1,'Administrador',NULL,762.71,0.00,0.00,137.29,0.00,900.00,900.00,0.00,0.00,'EMPRESA'),(98,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-01','2026-12-01 21:10:20','2026-12-01 21:10:20',NULL,_binary '\0',NULL,1,'Administrador',NULL,1062.71,0.00,0.00,137.29,0.00,1200.00,1200.00,0.00,0.00,'EMPRESA'),(99,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-01','2026-12-01 21:44:31','2026-12-01 21:44:31',NULL,_binary '\0',NULL,1,'Administrador',NULL,1062.71,0.00,0.00,137.29,0.00,1200.00,1200.00,0.00,0.00,'EMPRESA'),(100,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-01','2026-12-01 21:45:57','2026-12-01 21:45:57',NULL,_binary '\0',NULL,1,'Administrador',NULL,317.80,0.00,0.00,57.20,0.00,375.00,375.00,0.00,0.00,'EMPRESA'),(101,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-12-03','2026-12-03 15:30:24','2026-12-03 17:56:54',NULL,_binary '','2026-12-03 17:56:54',1,'Administrador',NULL,1525.42,0.00,0.00,274.58,0.00,1800.00,0.00,1800.00,0.00,'Las colinas santiago  c/29 #5'),(102,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-12-03','2026-12-03 15:35:42','2026-12-03 20:54:38',NULL,_binary '','2026-12-03 20:54:38',1,'Administrador',NULL,762.71,0.00,0.00,137.29,0.00,900.00,0.00,900.00,0.00,'Las colinas santiago  c/29 #5'),(103,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-03','2026-12-03 17:58:34','2026-12-03 17:58:34',NULL,_binary '\0',NULL,1,'Administrador',NULL,63.56,0.00,0.00,11.44,0.00,75.00,75.00,0.00,0.00,'EMPRESA'),(104,NULL,2,1,NULL,NULL,NULL,NULL,13,'25-5',1,'RAMON ALMONTE','2026-12-03','2026-12-03 18:33:41','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,1525.42,0.00,0.00,274.58,0.00,1800.00,1800.00,0.00,0.00,'25-5'),(105,NULL,2,1,NULL,NULL,NULL,NULL,13,'25-5',1,'RAMON ALMONTE','2026-12-03','2026-12-03 18:35:07','2026-12-03 18:38:25',NULL,_binary '\0',NULL,1,'Administrador',NULL,1062.71,0.00,0.00,137.29,0.00,1200.00,1200.00,0.00,0.00,'25-5'),(106,NULL,2,1,NULL,NULL,NULL,NULL,13,'25-5',2,'JOSE CARRAZCO','2026-12-03','2026-12-03 18:40:57','2026-12-03 18:41:47',NULL,_binary '\0',NULL,1,'Administrador',NULL,72.03,0.00,0.00,12.97,0.00,85.00,85.00,0.00,0.00,'25-5'),(107,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-03','2026-12-03 20:25:14','2026-12-03 20:25:14',NULL,_binary '\0',NULL,1,'Administrador',NULL,63.56,0.00,0.00,11.44,0.00,75.00,75.00,0.00,0.00,'EMPRESA'),(108,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-03','2026-12-03 20:49:37','2026-12-03 20:49:37',NULL,_binary '\0',NULL,1,'admin',NULL,953.39,0.00,0.00,171.61,0.00,1125.00,1125.00,0.00,0.00,'EMPRESA'),(109,NULL,1,2,NULL,NULL,NULL,NULL,15,'JOSE ALMANZAR',NULL,'N/A','2026-12-03','2026-12-03 20:51:33','2026-12-03 20:51:33',NULL,_binary '\0',NULL,1,'admin',NULL,25.42,0.00,0.00,4.58,0.00,30.00,0.00,30.00,0.00,'25-10 LAS COLINAS SANTIAGO'),(114,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-04','2026-12-04 12:51:04','2026-12-04 12:52:25',NULL,_binary '','2026-12-04 12:52:25',1,'Cajero',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(115,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-12-04','2026-12-04 12:53:23','2026-12-04 12:53:23',NULL,_binary '\0',NULL,1,'Cajero',NULL,165.25,0.00,0.00,29.75,0.00,195.00,0.00,195.00,0.00,'Las colinas santiago  c/29 #5'),(116,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-04','2026-12-04 18:06:37','2026-12-04 18:06:37',NULL,_binary '\0',NULL,1,'Cajero',NULL,59.32,0.00,0.00,10.68,0.00,70.00,70.00,0.00,0.00,'EMPRESA'),(117,NULL,2,1,NULL,NULL,NULL,NULL,13,'PUBLICO GENERAL',NULL,'N/A','2026-12-04','2026-12-04 18:50:09','2026-12-04 18:50:09',NULL,_binary '\0',NULL,1,'admin',NULL,35.00,0.00,0.00,0.00,0.00,35.00,35.00,0.00,0.00,'EMPRESA'),(118,NULL,1,2,NULL,NULL,NULL,NULL,14,'MAXIMILIANO ALMONTE RODRIGUEZ',NULL,'N/A','2026-12-04','2026-12-04 20:28:13','2026-12-04 20:28:13',NULL,_binary '\0',NULL,1,'admin',NULL,94.32,0.00,0.00,10.68,0.00,105.00,0.00,105.00,0.00,'Las colinas santiago  c/29 #5');
/*!40000 ALTER TABLE `factura_de_venta` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flyway_schema_history`
--

DROP TABLE IF EXISTS `flyway_schema_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flyway_schema_history` (
  `installed_rank` int NOT NULL,
  `version` varchar(50) DEFAULT NULL,
  `description` varchar(200) NOT NULL,
  `type` varchar(20) NOT NULL,
  `script` varchar(1000) NOT NULL,
  `checksum` int DEFAULT NULL,
  `installed_by` varchar(100) NOT NULL,
  `installed_on` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `execution_time` int NOT NULL,
  `success` tinyint(1) NOT NULL,
  PRIMARY KEY (`installed_rank`),
  KEY `flyway_schema_history_s_idx` (`success`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flyway_schema_history`
--

LOCK TABLES `flyway_schema_history` WRITE;
/*!40000 ALTER TABLE `flyway_schema_history` DISABLE KEYS */;
INSERT INTO `flyway_schema_history` VALUES (1,'20261112','Esquema base (dump + scripts sql/ hasta 2026-11-12)','BASELINE','Esquema base (dump + scripts sql/ hasta 2026-11-12)',NULL,'root','2026-11-17 21:47:36',0,1),(2,'20261117','montos decimal','SQL','V20261117__montos_decimal.sql',-1241807634,'root','2026-11-17 21:47:37',371,1),(3,'20261119','categorias colmado','SQL','V20261119__categorias_colmado.sql',1199025727,'root','2026-11-19 21:41:33',17,1),(4,'20261120','direccion factura 150','SQL','V20261120__direccion_factura_150.sql',1937476528,'root','2026-11-20 18:09:30',228,1),(5,'20261123','normalizar nombres articulos','SQL','V20261123__normalizar_nombres_articulos.sql',-2122455577,'root','2026-11-23 20:19:09',26,1),(6,'20261124','clasificacion abc','SQL','V20261124__clasificacion_abc.sql',-879228567,'root','2026-11-24 18:36:26',178,1),(7,'20261124.2','fecha creacion articulo','SQL','V20261124_2__fecha_creacion_articulo.sql',-519305029,'root','2026-11-24 19:24:04',730,1),(8,'20261124.3','abc demanda diaria','SQL','V20261124_3__abc_demanda_diaria.sql',-434279198,'root','2026-11-24 21:30:00',120,1),(9,'20261124.4','abc minimo maximo','SQL','V20261124_4__abc_minimo_maximo.sql',-659279276,'root','2026-11-24 21:41:58',96,1),(10,'20261125','conteo ciclico','SQL','V20261125__conteo_ciclico.sql',50362104,'root','2026-11-25 13:57:37',320,1),(11,'20261125.2','articulo para venta habilitado','SQL','V20261125_2__articulo_para_venta_habilitado.sql',851778331,'root','2026-11-25 16:47:25',302,1),(12,'20261127','merma anulacion','SQL','V20261127__merma_anulacion.sql',-1182312082,'root','2026-11-27 16:46:02',287,1),(13,'20261127.2','codigo barra unico','SQL','V20261127_2__codigo_barra_unico.sql',668461905,'root','2026-11-27 20:47:08',385,1),(14,'20261130','historial precio','SQL','V20261130__historial_precio.sql',-1165388144,'root','2026-11-30 21:48:31',234,1),(15,'20261201','envase retornable','SQL','V20261201__envase_retornable.sql',-489986088,'root','2026-12-01 20:10:48',1154,1),(16,'20261201.2','envase deposito pos','SQL','V20261201_2__envase_deposito_pos.sql',-258507966,'root','2026-12-01 20:44:46',316,1),(17,'20261201.3','deposito por envase','SQL','V20261201_3__deposito_por_envase.sql',1498536641,'root','2026-12-01 21:42:34',44,1),(18,'20261202','envase recepcion','SQL','V20261202__envase_recepcion.sql',1474214557,'root','2026-12-02 21:46:39',131,1),(19,'20261203','envase fiado','SQL','V20261203__envase_fiado.sql',688455854,'root','2026-12-03 12:28:39',119,1),(20,'20261203.2','liquidacion deposito vacios','SQL','V20261203_2__liquidacion_deposito_vacios.sql',1303506010,'root','2026-12-03 18:15:46',148,1),(21,'20261203.3','usuario seguridad','SQL','V20261203_3__usuario_seguridad.sql',-255989978,'root','2026-12-03 20:17:36',604,1),(22,'20261203.4','usuario rol','SQL','V20261203_4__usuario_rol.sql',2103023471,'root','2026-12-03 21:28:12',353,1),(23,'20261204','bitacora acceso','SQL','V20261204__bitacora_acceso.sql',88481960,'root','2026-12-04 13:17:18',100,1),(24,'20261204.2','quitar roles viejos','SQL','V20261204_2__quitar_roles_viejos.sql',316239903,'root','2026-12-04 15:16:57',455,1),(25,'20261204.3','permiso rol','SQL','V20261204_3__permiso_rol.sql',577828566,'root','2026-12-04 17:49:00',78,1);
/*!40000 ALTER TABLE `flyway_schema_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `historial_limite_credito`
--

DROP TABLE IF EXISTS `historial_limite_credito`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `historial_limite_credito` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `cliente` int NOT NULL,
  `limite_anterior` decimal(12,2) DEFAULT NULL,
  `limite_nuevo` decimal(12,2) DEFAULT NULL,
  `motivo` varchar(255) DEFAULT NULL,
  `usuario` varchar(100) DEFAULT NULL,
  `fecha` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`codigo`),
  KEY `idx_hist_limite_cliente` (`cliente`,`fecha`),
  CONSTRAINT `fk_hist_limite_cliente` FOREIGN KEY (`cliente`) REFERENCES `cliente` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `historial_limite_credito`
--

LOCK TABLES `historial_limite_credito` WRITE;
/*!40000 ALTER TABLE `historial_limite_credito` DISABLE KEYS */;
/*!40000 ALTER TABLE `historial_limite_credito` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `historial_precio`
--

DROP TABLE IF EXISTS `historial_precio`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `historial_precio` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `articulo_empaque` int NOT NULL,
  `articulo` int NOT NULL,
  `precio_anterior` decimal(12,2) DEFAULT NULL,
  `precio_nuevo` decimal(12,2) DEFAULT NULL,
  `fecha` datetime NOT NULL,
  `usuario` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_historial_precio_articulo` (`articulo`),
  KEY `idx_historial_precio_fecha` (`fecha`),
  KEY `idx_historial_precio_empaque` (`articulo_empaque`,`fecha`),
  CONSTRAINT `fk_historial_precio_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`) ON DELETE CASCADE,
  CONSTRAINT `fk_historial_precio_empaque` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `historial_precio`
--

LOCK TABLES `historial_precio` WRITE;
/*!40000 ALTER TABLE `historial_precio` DISABLE KEYS */;
INSERT INTO `historial_precio` VALUES (1,52,33,800.00,850.00,'2026-12-01 13:51:13','admin'),(2,52,33,850.00,800.00,'2026-12-01 13:53:09','admin'),(3,91,44,NULL,130.00,'2026-12-01 13:54:41','admin'),(4,92,9,NULL,75.00,'2026-12-01 16:33:56','admin'),(5,96,9,NULL,900.00,'2026-12-02 17:58:11','admin');
/*!40000 ALTER TABLE `historial_precio` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `liquidacion_delivery`
--

DROP TABLE IF EXISTS `liquidacion_delivery`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `liquidacion_delivery` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` datetime NOT NULL,
  `delivery` int NOT NULL,
  `nombre_usuario` varchar(100) DEFAULT NULL,
  `efectivo_esperado` decimal(18,2) NOT NULL DEFAULT '0.00',
  `deposito_vacios` decimal(18,2) NOT NULL DEFAULT '0.00',
  `efectivo_recibido` decimal(18,2) NOT NULL DEFAULT '0.00',
  `transferencia_recibida` decimal(18,2) NOT NULL DEFAULT '0.00',
  `referencia_transferencia` varchar(100) DEFAULT NULL,
  `diferencia` decimal(18,2) NOT NULL DEFAULT '0.00',
  `faltante_cargado` decimal(18,2) NOT NULL DEFAULT '0.00',
  `total_fiado` decimal(18,2) NOT NULL DEFAULT '0.00',
  `total_liquidado` decimal(18,2) NOT NULL DEFAULT '0.00',
  `observacion` varchar(500) DEFAULT NULL,
  `anulada` tinyint(1) NOT NULL DEFAULT '0',
  `fecha_anulacion` datetime DEFAULT NULL,
  `motivo_anulacion` varchar(300) DEFAULT NULL,
  `usuario_anulacion` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_liq_delivery_fecha` (`fecha`),
  KEY `idx_liq_delivery_motorista` (`delivery`),
  CONSTRAINT `fk_liq_delivery_motorista` FOREIGN KEY (`delivery`) REFERENCES `delivery` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `liquidacion_delivery`
--

LOCK TABLES `liquidacion_delivery` WRITE;
/*!40000 ALTER TABLE `liquidacion_delivery` DISABLE KEYS */;
INSERT INTO `liquidacion_delivery` VALUES (1,'2026-11-17 10:22:35',1,'Admin',70.00,0.00,70.00,0.00,NULL,0.00,0.00,0.00,70.00,'',0,NULL,NULL,NULL),(2,'2026-11-18 15:21:05',1,'Admin',70.00,0.00,70.00,0.00,NULL,0.00,0.00,0.00,70.00,'',0,NULL,NULL,NULL),(3,'2026-11-19 14:41:23',3,'Admin',0.00,0.00,0.00,0.00,NULL,0.00,0.00,350.00,350.00,'',0,NULL,NULL,NULL),(4,'2026-11-20 10:58:30',1,'Admin',0.00,0.00,0.00,0.00,NULL,0.00,0.00,70.00,70.00,'',0,NULL,NULL,NULL),(5,'2026-11-23 10:27:24',1,'Admin',385.00,0.00,385.00,0.00,NULL,0.00,0.00,0.00,385.00,'',0,NULL,NULL,NULL),(6,'2026-11-23 10:28:12',3,'Admin',35.00,0.00,20.00,0.00,NULL,-15.00,15.00,0.00,35.00,'el cliente no enia mas',0,NULL,NULL,NULL),(7,'2026-12-03 14:38:25',1,'Admin',3460.00,0.00,3460.00,0.00,NULL,0.00,0.00,70.00,3530.00,'',0,NULL,NULL,NULL),(8,'2026-12-03 14:41:47',2,'Admin',330.00,0.00,300.00,0.00,NULL,-30.00,30.00,175.00,505.00,'me quedo a deber 30',0,NULL,NULL,NULL);
/*!40000 ALTER TABLE `liquidacion_delivery` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lote`
--

DROP TABLE IF EXISTS `lote`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lote` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `articulo` int NOT NULL,
  `numero_lote` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_vencimiento` date DEFAULT NULL,
  `fecha_entrada` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `costo_unitario` decimal(12,4) DEFAULT NULL COMMENT 'costo por unidad base al entrar',
  `proveedor` int DEFAULT NULL,
  `documento_origen` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Ej: REC-15, ENT-8, INICIAL',
  `activo` bit(1) NOT NULL DEFAULT b'1',
  `creado_por` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_lote_articulo_numero` (`articulo`,`numero_lote`),
  KEY `idx_lote_articulo_vence` (`articulo`,`fecha_vencimiento`),
  KEY `idx_lote_vence` (`fecha_vencimiento`),
  KEY `fk_lote_proveedor` (`proveedor`),
  CONSTRAINT `fk_lote_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`),
  CONSTRAINT `fk_lote_proveedor` FOREIGN KEY (`proveedor`) REFERENCES `proveedor` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=194 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lote`
--

LOCK TABLES `lote` WRITE;
/*!40000 ALTER TABLE `lote` DISABLE KEYS */;
INSERT INTO `lote` VALUES (1,39,'L20261117','2026-11-23','2026-11-17 10:09:47',25.0000,10,'REC-2',_binary '','SISTEMA'),(2,38,'L20261117','2026-12-01','2026-11-17 10:13:53',50.0000,NULL,'ENT-3',_binary '','SISTEMA'),(186,39,'L20261119','2026-11-25','2026-11-19 17:00:15',25.0000,NULL,'ENT-65',_binary '','SISTEMA'),(187,2,'L20261120','2026-12-05','2026-11-20 08:14:16',75.9500,NULL,'ENT-66',_binary '','SISTEMA'),(188,39,'L20261120','2026-11-26','2026-11-20 08:26:55',25.0000,8,'REC-21',_binary '','SISTEMA'),(189,38,'L20261120','2026-12-04','2026-11-20 16:44:58',50.0000,NULL,'ENT-70',_binary '','Admin'),(190,40,'L20261123','2026-11-28','2026-11-23 16:29:43',25.0000,8,'REC-22',_binary '','SISTEMA'),(191,2,'L20261125','2026-12-10','2026-11-25 11:40:54',75.9500,NULL,'ENT-76',_binary '','SISTEMA'),(192,38,'L20261125','2026-12-09','2026-11-25 11:40:55',50.0000,NULL,'ENT-76',_binary '','SISTEMA'),(193,38,'L20261204','2026-12-18','2026-12-04 08:59:25',50.0000,NULL,'ENT-96',_binary '','admin');
/*!40000 ALTER TABLE `lote` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lote_almacen`
--

DROP TABLE IF EXISTS `lote_almacen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lote_almacen` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `lote` int NOT NULL,
  `almacen` int NOT NULL,
  `existencia` decimal(12,2) NOT NULL DEFAULT '0.00',
  `fecha_actualizacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_lote_almacen` (`lote`,`almacen`),
  KEY `idx_lote_almacen_existencia` (`almacen`,`existencia`),
  CONSTRAINT `fk_lote_almacen_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_lote_almacen_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=174 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lote_almacen`
--

LOCK TABLES `lote_almacen` WRITE;
/*!40000 ALTER TABLE `lote_almacen` DISABLE KEYS */;
INSERT INTO `lote_almacen` VALUES (1,1,1,0.00,'2026-11-17 14:10:41'),(2,1,2,1.00,'2026-12-04 20:28:12'),(3,2,1,3.00,'2026-11-17 15:44:19'),(4,2,2,0.00,'2026-11-20 20:08:24'),(164,186,2,0.00,'2026-11-19 21:25:48'),(165,187,1,0.00,'2026-11-23 18:54:45'),(166,187,2,0.00,'2026-11-25 16:44:19'),(167,188,2,0.00,'2026-11-20 19:59:26'),(168,189,2,33.00,'2026-12-04 20:28:13'),(169,190,2,44.00,'2026-11-23 21:37:23'),(170,191,1,0.00,'2026-11-25 21:24:05'),(171,192,1,27.00,'2026-12-04 12:59:52'),(172,191,2,2.00,'2026-12-04 18:06:37'),(173,193,1,3.00,'2026-12-04 13:00:25');
/*!40000 ALTER TABLE `lote_almacen` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `merma`
--

DROP TABLE IF EXISTS `merma`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `merma` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date NOT NULL,
  `fecha_registro` timestamp NOT NULL,
  `almacen` int NOT NULL,
  `tipo_merma` int NOT NULL,
  `observacion` varchar(500) DEFAULT NULL,
  `usuario` int DEFAULT NULL,
  `nombre_usuario` varchar(100) DEFAULT NULL,
  `salida_inventario` int DEFAULT NULL,
  `anulada` bit(1) NOT NULL DEFAULT b'0',
  `fecha_anulacion` datetime DEFAULT NULL,
  `motivo_anulacion` varchar(255) DEFAULT NULL,
  `usuario_anulacion` varchar(100) DEFAULT NULL,
  `entrada_anulacion` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_merma_salida_inventario` (`salida_inventario`),
  KEY `fk_merma_almacen` (`almacen`),
  KEY `fk_merma_tipo_merma` (`tipo_merma`),
  KEY `fk_merma_usuario_idx` (`usuario`),
  KEY `fk_merma_entrada_anulacion` (`entrada_anulacion`),
  CONSTRAINT `fk_merma_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_merma_entrada_anulacion` FOREIGN KEY (`entrada_anulacion`) REFERENCES `entrada_inventario` (`codigo`),
  CONSTRAINT `fk_merma_salida_inventario` FOREIGN KEY (`salida_inventario`) REFERENCES `salida_inventario` (`codigo`),
  CONSTRAINT `fk_merma_tipo_merma` FOREIGN KEY (`tipo_merma`) REFERENCES `tipo_merma` (`codigo`),
  CONSTRAINT `fk_merma_usuario` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `merma`
--

LOCK TABLES `merma` WRITE;
/*!40000 ALTER TABLE `merma` DISABLE KEYS */;
INSERT INTO `merma` VALUES (1,'2026-11-26','2026-11-26 21:37:51',1,2,'',1,'ADMIN',154,_binary '','2026-11-27 15:19:14','error en el proceso','ADMIN',79),(2,'2026-11-26','2026-11-26 21:39:54',1,1,'',1,'ADMIN',155,_binary '\0',NULL,NULL,NULL,NULL),(3,'2026-11-27','2026-11-27 19:10:40',2,4,'',1,'ADMIN',156,_binary '\0',NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `merma` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `modulo`
--

DROP TABLE IF EXISTS `modulo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `modulo` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(30) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `modulo`
--

LOCK TABLES `modulo` WRITE;
/*!40000 ALTER TABLE `modulo` DISABLE KEYS */;
INSERT INTO `modulo` VALUES (1,'INVENTARIO'),(2,'COMPRA'),(3,'VENTA'),(4,'FINANZAS');
/*!40000 ALTER TABLE `modulo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `moneda`
--

DROP TABLE IF EXISTS `moneda`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `moneda` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(30) NOT NULL,
  `simbolo` varchar(10) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `moneda`
--

LOCK TABLES `moneda` WRITE;
/*!40000 ALTER TABLE `moneda` DISABLE KEYS */;
/*!40000 ALTER TABLE `moneda` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `movimiento_envase`
--

DROP TABLE IF EXISTS `movimiento_envase`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_envase` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `envase` int NOT NULL,
  `fecha` datetime NOT NULL,
  `tipo` varchar(20) NOT NULL,
  `cantidad` int NOT NULL,
  `saldo` int NOT NULL,
  `comentario` varchar(200) DEFAULT NULL,
  `usuario` varchar(50) DEFAULT NULL,
  `factura` int DEFAULT NULL,
  `recepcion` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_movimiento_envase_fecha` (`envase`,`fecha`),
  KEY `idx_movimiento_envase_factura` (`factura`),
  KEY `idx_movimiento_envase_recepcion` (`recepcion`),
  CONSTRAINT `fk_movimiento_envase_envase` FOREIGN KEY (`envase`) REFERENCES `envase` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `movimiento_envase`
--

LOCK TABLES `movimiento_envase` WRITE;
/*!40000 ALTER TABLE `movimiento_envase` DISABLE KEYS */;
INSERT INTO `movimiento_envase` VALUES (1,1,'2026-12-01 16:29:12','CONTEO',24,24,'Conteo fÃ­sico','admin',NULL,NULL),(2,1,'2026-12-01 16:30:06','ROTO',-2,22,'cliente rompio','admin',NULL,NULL),(3,1,'2026-12-01 17:07:37','DEVUELTO_CLIENTE',12,34,'Venta #97','Administrador',97,NULL),(4,1,'2026-12-01 17:52:38','DEPOSITO_DEVUELTO',1,35,'Se devolviÃ³ RD$ 300.00 de depÃ³sito','Administrador',NULL,NULL),(5,1,'2026-12-03 08:18:04','ENTREGADO_PROVEEDOR',-5,30,'RecepciÃ³n #29 Â· Samuel GrullÃ³n','Admin',NULL,29),(6,1,'2026-12-03 11:35:42','DEVUELTO_CLIENTE',1,31,'Venta #102','Administrador',102,NULL),(7,1,'2026-12-03 11:37:41','DEVUELTO_FIADO',1,32,'MAXIMILIANO ALMONTE RODRIGUEZ devolviÃ³ lo fiado','Administrador',NULL,NULL),(8,1,'2026-12-03 14:31:07','ENTREGADO_PROVEEDOR',-20,12,'RecepciÃ³n #32 Â· Samuel GrullÃ³n','Admin',NULL,32),(9,1,'2026-12-03 14:38:25','ENTREGADO_MOTORISTA',2,14,'Delivery #104 Â· RAMON ALMONTE','Admin',104,NULL),(10,1,'2026-12-03 16:49:37','DEVUELTO_CLIENTE',1,15,'Venta #108','admin',108,NULL),(11,1,'2026-12-03 16:54:38','ANULACION_VENTA',-1,14,'AnulaciÃ³n de la venta #102','admin',102,NULL);
/*!40000 ALTER TABLE `movimiento_envase` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `movimiento_inventario`
--

DROP TABLE IF EXISTS `movimiento_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `articulo` int NOT NULL,
  `almacen` int NOT NULL,
  `tipo_movimiento` int NOT NULL COMMENT 'ENTRADA, SALIDA, AJUSTE_INCREMENTO, AJUSTE_DECREMENTO',
  `tipo_documento` int NOT NULL COMMENT 'COMPRA, VENTA, AJUSTE, DEVOLUCION',
  `numero_documento` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Ej: AJ-2026-0001, FAC-10023',
  `cantidad` decimal(12,2) NOT NULL,
  `existencia_anterior` decimal(12,2) NOT NULL,
  `existencia_nueva` decimal(12,2) NOT NULL,
  `fecha_movimiento` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `usuario` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `observacion` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `articulo_empaque` int DEFAULT NULL,
  `factor_conversion` decimal(12,2) DEFAULT NULL,
  `cantidad_empaque` decimal(12,2) DEFAULT NULL,
  `sub_total` decimal(12,2) DEFAULT NULL,
  `itbis` decimal(12,2) DEFAULT NULL,
  `total` decimal(12,2) DEFAULT NULL,
  `lote` int DEFAULT NULL,
  `existencia_lote_anterior` decimal(12,2) DEFAULT NULL,
  `existencia_lote_nueva` decimal(12,2) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `idx_mov_inv_articulo_fecha` (`articulo`,`fecha_movimiento` DESC),
  KEY `idx_mov_inv_fecha` (`fecha_movimiento`),
  KEY `idx_mov_inv_documento` (`tipo_documento`,`numero_documento`),
  KEY `fk_mov_inv_tp_mov_idx` (`tipo_movimiento`),
  KEY `fk_mov_inv_almacen_idx` (`almacen`),
  KEY `fk_mov_inv_art_empaque_idx` (`articulo_empaque`),
  KEY `idx_mov_inv_lote` (`lote`),
  CONSTRAINT `fk_mov_inv_almacen` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_mov_inv_art_empaque` FOREIGN KEY (`articulo_empaque`) REFERENCES `articulo_empaque` (`codigo`),
  CONSTRAINT `fk_mov_inv_articulo` FOREIGN KEY (`articulo`) REFERENCES `articulo` (`codigo`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_mov_inv_lote` FOREIGN KEY (`lote`) REFERENCES `lote` (`codigo`),
  CONSTRAINT `fk_mov_inv_tp_docu` FOREIGN KEY (`tipo_documento`) REFERENCES `tipo_documento` (`codigo`),
  CONSTRAINT `fk_mov_inv_tp_mov` FOREIGN KEY (`tipo_movimiento`) REFERENCES `tipo_movimiento` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=423 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `movimiento_inventario`
--

LOCK TABLES `movimiento_inventario` WRITE;
/*!40000 ALTER TABLE `movimiento_inventario` DISABLE KEYS */;
INSERT INTO `movimiento_inventario` VALUES (1,39,1,1,1,'ENT-1',20.00,0.00,20.00,'2026-11-17 10:09:47','SISTEMA','Entrada por Recepcion de Mercancia #2. prueba',83,1.00,20.00,500.00,0.00,500.00,1,0.00,20.00),(2,39,1,2,2,'SAL-1',20.00,20.00,0.00,'2026-11-17 10:10:41','SISTEMA','Salida por Traslado de Inventario #1. ',83,1.00,20.00,500.00,0.00,500.00,1,20.00,0.00),(3,39,2,1,1,'ENT-2',20.00,0.00,20.00,'2026-11-17 10:10:41','SISTEMA','Entrada por Traslado de Mercancia #1. ',83,1.00,20.00,500.00,0.00,500.00,1,0.00,20.00),(4,39,2,2,2,'SAL-1',2.00,20.00,18.00,'2026-11-17 10:11:16','Administrador','Salida automÃ¡tica por Factura POS #1',83,1.00,2.00,50.00,0.00,50.00,1,20.00,18.00),(5,38,1,1,1,'ENT-3',10.00,0.00,10.00,'2026-11-17 10:13:53','SISTEMA','Entrada por Ajuste de Inventario #1. aumento',82,1.00,10.00,500.00,0.00,500.00,2,0.00,10.00),(6,38,1,2,2,'SAL-2',10.00,10.00,0.00,'2026-11-17 10:15:55','SISTEMA','Salida por Traslado de Inventario #2. ',82,1.00,10.00,500.00,0.00,500.00,2,10.00,0.00),(7,38,2,1,1,'ENT-4',10.00,0.00,10.00,'2026-11-17 10:15:55','SISTEMA','Entrada por Traslado de Mercancia #2. ',82,1.00,10.00,500.00,0.00,500.00,2,0.00,10.00),(8,38,2,2,2,'SAL-2',1.00,10.00,9.00,'2026-11-17 10:16:22','Administrador','Salida automÃ¡tica por Factura POS #2',82,1.00,1.00,50.00,0.00,50.00,2,10.00,9.00),(9,37,1,1,1,'ENT-5',30.00,0.00,30.00,'2026-11-17 10:18:03','SISTEMA','Entrada por Recepcion de Mercancia #3. cafe',80,1.00,30.00,6000.00,0.00,6000.00,NULL,NULL,NULL),(10,37,1,2,2,'SAL-3',10.00,30.00,20.00,'2026-11-17 10:19:10','SISTEMA','Salida por Traslado de Inventario #3. cafe',80,1.00,10.00,2000.00,0.00,2000.00,NULL,NULL,NULL),(11,37,2,1,1,'ENT-6',10.00,0.00,10.00,'2026-11-17 10:19:11','SISTEMA','Entrada por Traslado de Mercancia #3. cafe',80,1.00,10.00,2000.00,0.00,2000.00,NULL,NULL,NULL),(12,37,2,2,2,'SAL-3',1.00,10.00,9.00,'2026-11-17 10:19:44','Administrador','Salida automÃ¡tica por Factura POS #3',80,1.00,1.00,200.00,0.00,200.00,NULL,NULL,NULL),(13,39,2,2,2,'SAL-7',1.00,18.00,17.00,'2026-11-17 11:43:07','Administrador','Salida automÃ¡tica por Factura POS #4',83,1.00,1.00,25.00,0.00,25.00,1,18.00,17.00),(14,38,2,2,2,'SAL-7',1.00,9.00,8.00,'2026-11-17 11:43:07','Administrador','Salida automÃ¡tica por Factura POS #4',82,1.00,1.00,50.00,0.00,50.00,2,9.00,8.00),(15,38,1,1,1,'ENT-7',3.00,0.00,3.00,'2026-11-17 11:44:19','SISTEMA','Entrada por Recepcion de Mercancia #4. compra a credito',82,1.00,3.00,150.00,0.00,150.00,2,0.00,3.00),(49,39,2,2,2,'SAL-14',3.00,17.00,14.00,'2026-11-17 14:32:12','Administrador','Salida automÃ¡tica por Factura POS #5',83,1.00,3.00,75.00,0.00,75.00,1,17.00,14.00),(50,39,2,2,2,'SAL-15',1.00,14.00,13.00,'2026-11-17 17:53:19','Administrador','Salida automÃ¡tica por Factura POS #6',83,1.00,1.00,25.00,0.00,25.00,1,14.00,13.00),(84,39,2,2,2,'SAL-22',1.00,13.00,12.00,'2026-11-18 15:12:34','Administrador','Salida automÃ¡tica por Factura POS #7',83,1.00,1.00,25.00,0.00,25.00,1,13.00,12.00),(85,38,2,2,2,'SAL-23',1.00,8.00,7.00,'2026-11-18 15:19:40','Administrador','Salida automÃ¡tica por Factura POS #8',82,1.00,1.00,50.00,0.00,50.00,2,8.00,7.00),(152,37,2,2,2,'SAL-36',1.00,9.00,8.00,'2026-11-19 14:39:50','Administrador','Salida automÃ¡tica por Factura POS #9',80,1.00,1.00,200.00,0.00,200.00,NULL,NULL,NULL),(153,38,2,2,2,'SAL-36',1.00,7.00,6.00,'2026-11-19 14:39:50','Administrador','Salida automÃ¡tica por Factura POS #9',82,1.00,1.00,50.00,0.00,50.00,2,7.00,6.00),(154,39,2,2,2,'SAL-37',10.00,12.00,2.00,'2026-11-19 14:40:39','Administrador','Salida automÃ¡tica por Factura POS #10',83,1.00,10.00,250.00,0.00,250.00,1,12.00,2.00),(155,39,2,2,2,'SAL-38',1.00,2.00,1.00,'2026-11-19 15:06:35','Administrador','Salida automÃ¡tica por Factura POS #11',83,1.00,1.00,25.00,0.00,25.00,1,2.00,1.00),(156,37,2,2,2,'SAL-38',1.00,8.00,7.00,'2026-11-19 15:06:35','Administrador','Salida automÃ¡tica por Factura POS #11',80,1.00,1.00,200.00,0.00,200.00,NULL,NULL,NULL),(157,39,2,1,1,'ENT-36',1.00,1.00,2.00,'2026-11-19 15:07:45','Administrador','Entrada por anulacion de venta #11. ',83,1.00,1.00,25.00,0.00,25.00,1,1.00,2.00),(158,37,2,1,1,'ENT-36',1.00,7.00,8.00,'2026-11-19 15:07:45','Administrador','Entrada por anulacion de venta #11. ',80,1.00,1.00,200.00,0.00,200.00,NULL,NULL,NULL),(291,39,2,2,2,'SAL-72',2.00,2.00,0.00,'2026-11-19 16:58:13','Administrador','Salida automÃ¡tica por Factura POS #21',83,1.00,2.00,50.00,0.00,50.00,1,2.00,0.00),(292,39,2,1,1,'ENT-65',5.00,0.00,5.00,'2026-11-19 17:00:15','SISTEMA','Entrada por Ajuste de Inventario #18. aumento',83,1.00,5.00,125.00,0.00,125.00,186,0.00,5.00),(293,39,2,2,2,'SAL-73',1.00,5.00,4.00,'2026-11-19 17:05:30','Administrador','Salida automÃ¡tica por Factura POS #22',83,1.00,1.00,25.00,0.00,25.00,186,5.00,4.00),(295,39,2,2,2,'SAL-78',1.00,4.00,3.00,'2026-11-19 17:21:04','Administrador','Salida automÃ¡tica por Factura POS #27',83,1.00,1.00,25.00,0.00,25.00,186,4.00,3.00),(296,39,2,2,2,'SAL-79',3.00,3.00,0.00,'2026-11-19 17:25:48','Administrador','Salida automÃ¡tica por Factura POS #28',83,1.00,3.00,75.00,0.00,75.00,186,3.00,0.00),(297,38,2,2,2,'SAL-80',1.00,6.00,5.00,'2026-11-19 17:47:36','Administrador','Salida automÃ¡tica por Factura POS #29',82,1.00,1.00,50.00,0.00,50.00,2,6.00,5.00),(298,2,1,1,1,'ENT-66',10.00,0.00,10.00,'2026-11-20 08:14:16','SISTEMA','Entrada por Ajuste de Inventario #19. aumento',62,1.00,10.00,759.50,0.00,759.50,187,0.00,10.00),(299,2,1,2,2,'SAL-83',5.00,10.00,5.00,'2026-11-20 08:17:36','SISTEMA','Salida por Traslado de Inventario #4. ',62,1.00,5.00,379.75,0.00,379.75,187,10.00,5.00),(300,2,2,1,1,'ENT-67',5.00,0.00,5.00,'2026-11-20 08:17:36','SISTEMA','Entrada por Traslado de Mercancia #4. ',62,1.00,5.00,379.75,0.00,379.75,187,0.00,5.00),(301,2,2,2,2,'SAL-84',1.00,5.00,4.00,'2026-11-20 08:18:52','Administrador','Salida automÃ¡tica por Factura POS #32',62,1.00,1.00,75.95,0.00,75.95,187,5.00,4.00),(302,39,2,1,1,'ENT-68',20.00,0.00,20.00,'2026-11-20 08:26:55','SISTEMA','Entrada por Recepcion de Mercancia #21. 13241',83,1.00,20.00,500.00,0.00,500.00,188,0.00,20.00),(303,2,2,2,2,'SAL-85',1.00,4.00,3.00,'2026-11-20 08:39:08','Administrador','Salida automÃ¡tica por Factura POS #33',62,1.00,1.00,75.95,0.00,75.95,187,4.00,3.00),(304,2,2,2,2,'SAL-86',1.00,3.00,2.00,'2026-11-20 08:39:43','Administrador','Salida automÃ¡tica por Factura POS #34',62,1.00,1.00,75.95,0.00,75.95,187,3.00,2.00),(305,2,2,1,1,'ENT-69',1.00,2.00,3.00,'2026-11-20 08:40:00','Administrador','Entrada por anulacion de venta #34. ',62,1.00,1.00,75.95,0.00,75.95,187,2.00,3.00),(306,2,2,2,2,'SAL-87',1.00,3.00,2.00,'2026-11-20 08:47:52','Administrador','Salida automÃ¡tica por Factura POS #35',62,1.00,1.00,75.95,0.00,75.95,187,3.00,2.00),(307,2,2,2,2,'SAL-88',1.00,2.00,1.00,'2026-11-20 10:21:07','Administrador','Salida automÃ¡tica por Factura POS #36',62,1.00,1.00,75.95,0.00,75.95,187,2.00,1.00),(308,39,2,2,2,'SAL-90',3.00,20.00,17.00,'2026-11-20 10:35:54','Administrador','Salida automÃ¡tica por Factura POS #38',83,1.00,3.00,75.00,0.00,75.00,188,20.00,17.00),(309,38,2,2,2,'SAL-91',2.00,5.00,3.00,'2026-11-20 10:36:22','Administrador','Salida automÃ¡tica por Factura POS #39',82,1.00,2.00,100.00,0.00,100.00,2,5.00,3.00),(310,39,2,2,2,'SAL-92',1.00,17.00,16.00,'2026-11-20 10:53:10','Administrador','Salida automÃ¡tica por Factura POS #40',83,1.00,1.00,25.00,0.00,25.00,188,17.00,16.00),(311,38,2,2,2,'SAL-93',1.00,3.00,2.00,'2026-11-20 11:02:01','Administrador','Salida automÃ¡tica por Factura POS #41',82,1.00,1.00,50.00,0.00,50.00,2,3.00,2.00),(312,38,2,2,2,'SAL-94',1.00,2.00,1.00,'2026-11-20 14:03:33','Administrador','Salida automÃ¡tica por Factura POS #42',82,1.00,1.00,50.00,0.00,50.00,2,2.00,1.00),(313,2,2,2,2,'SAL-96',1.00,1.00,0.00,'2026-11-20 14:16:04','Administrador','Salida automÃ¡tica por Factura POS #44',62,1.00,1.00,75.95,0.00,75.95,187,1.00,0.00),(314,39,2,2,2,'SAL-99',1.00,16.00,15.00,'2026-11-20 14:23:24','Administrador','Salida automÃ¡tica por Factura POS #47',83,1.00,1.00,25.00,0.00,25.00,188,16.00,15.00),(315,39,2,2,2,'SAL-100',2.00,15.00,13.00,'2026-11-20 14:24:34','Administrador','Salida automÃ¡tica por Factura POS #48',83,1.00,2.00,50.00,0.00,50.00,188,15.00,13.00),(316,39,2,2,2,'SAL-101',1.00,13.00,12.00,'2026-11-20 14:28:49','Administrador','Salida automÃ¡tica por Factura POS #49',83,1.00,1.00,25.00,0.00,25.00,188,13.00,12.00),(317,39,2,2,2,'SAL-102',1.00,12.00,11.00,'2026-11-20 14:29:44','Administrador','Salida automÃ¡tica por Factura POS #50',83,1.00,1.00,25.00,0.00,25.00,188,12.00,11.00),(318,39,2,2,2,'SAL-103',1.00,11.00,10.00,'2026-11-20 14:55:23','Administrador','Salida automÃ¡tica por Factura POS #51',83,1.00,1.00,25.00,0.00,25.00,188,11.00,10.00),(319,37,2,2,2,'SAL-104',1.00,8.00,7.00,'2026-11-20 14:56:47','Administrador','Salida automÃ¡tica por Factura POS #52',80,1.00,1.00,200.00,0.00,200.00,NULL,NULL,NULL),(320,39,2,2,2,'SAL-105',1.00,10.00,9.00,'2026-11-20 15:44:22','Administrador','Salida automÃ¡tica por Factura POS #53',83,1.00,1.00,25.00,0.00,25.00,188,10.00,9.00),(321,39,2,2,2,'SAL-106',1.00,9.00,8.00,'2026-11-20 15:45:10','Administrador','Salida automÃ¡tica por Factura POS #54',83,1.00,1.00,25.00,0.00,25.00,188,9.00,8.00),(322,39,2,2,2,'SAL-107',1.00,8.00,7.00,'2026-11-20 15:45:31','Administrador','Salida automÃ¡tica por Factura POS #55',83,1.00,1.00,25.00,0.00,25.00,188,8.00,7.00),(323,39,2,2,2,'SAL-108',1.00,7.00,6.00,'2026-11-20 15:45:55','Administrador','Salida automÃ¡tica por Factura POS #56',83,1.00,1.00,25.00,0.00,25.00,188,7.00,6.00),(324,39,2,2,2,'SAL-109',1.00,6.00,5.00,'2026-11-20 15:47:00','Administrador','Salida automÃ¡tica por Factura POS #57',83,1.00,1.00,25.00,0.00,25.00,188,6.00,5.00),(325,39,2,2,2,'SAL-110',1.00,5.00,4.00,'2026-11-20 15:54:46','Administrador','Salida automÃ¡tica por Factura POS #58',83,1.00,1.00,25.00,0.00,25.00,188,5.00,4.00),(326,39,2,2,2,'SAL-111',1.00,4.00,3.00,'2026-11-20 15:55:18','Administrador','Salida automÃ¡tica por Factura POS #59',83,1.00,1.00,25.00,0.00,25.00,188,4.00,3.00),(327,39,2,2,2,'SAL-112',1.00,3.00,2.00,'2026-11-20 15:56:08','Administrador','Salida automÃ¡tica por Factura POS #60',83,1.00,1.00,25.00,0.00,25.00,188,3.00,2.00),(328,39,2,2,2,'SAL-113',1.00,2.00,1.00,'2026-11-20 15:58:36','Administrador','Salida automÃ¡tica por Factura POS #61',83,1.00,1.00,25.00,0.00,25.00,188,2.00,1.00),(329,39,2,2,2,'SAL-114',1.00,1.00,0.00,'2026-11-20 15:59:27','Administrador','Salida automÃ¡tica por Factura POS #62',83,1.00,1.00,25.00,0.00,25.00,188,1.00,0.00),(330,38,2,2,2,'SAL-115',1.00,1.00,0.00,'2026-11-20 16:08:25','Administrador','Salida automÃ¡tica por Factura POS #63',82,1.00,1.00,50.00,0.00,50.00,2,1.00,0.00),(331,38,2,1,1,'ENT-70',50.00,0.00,50.00,'2026-11-20 16:44:58','Admin','aumento',82,1.00,50.00,2500.00,0.00,2500.00,189,0.00,50.00),(332,38,2,2,2,'SAL-118',1.00,50.00,49.00,'2026-11-20 16:45:19','Administrador','Salida automÃ¡tica por Factura POS #66',82,1.00,1.00,50.00,0.00,50.00,189,50.00,49.00),(333,38,2,2,2,'SAL-119',2.00,49.00,47.00,'2026-11-20 16:50:21','Administrador','Salida automÃ¡tica por Factura POS #67',82,1.00,2.00,100.00,0.00,100.00,189,49.00,47.00),(334,38,2,2,2,'SAL-122',2.00,47.00,45.00,'2026-11-23 10:08:22','Administrador','Salida automÃ¡tica por Factura POS #70',82,1.00,2.00,100.00,0.00,100.00,189,47.00,45.00),(335,38,2,2,2,'SAL-123',1.00,45.00,44.00,'2026-11-23 10:25:52','Administrador','Salida automÃ¡tica por Factura POS #71',82,1.00,1.00,50.00,0.00,50.00,189,45.00,44.00),(336,38,2,2,2,'SAL-124',1.00,44.00,43.00,'2026-11-23 11:36:17','Administrador','Salida automÃ¡tica por Factura POS #72',82,1.00,1.00,50.00,0.00,50.00,189,44.00,43.00),(337,38,2,2,2,'SAL-125',1.00,43.00,42.00,'2026-11-23 13:17:24','Administrador','Salida automÃ¡tica por Factura POS #73',82,1.00,1.00,50.00,0.00,50.00,189,43.00,42.00),(338,38,2,2,2,'SAL-126',1.00,42.00,41.00,'2026-11-23 13:27:50','Administrador','Salida automÃ¡tica por Factura POS #74',82,1.00,1.00,50.00,0.00,50.00,189,42.00,41.00),(339,38,2,2,2,'SAL-127',1.00,41.00,40.00,'2026-11-23 13:28:21','Administrador','Salida automÃ¡tica por Factura POS #75',82,1.00,1.00,50.00,0.00,50.00,189,41.00,40.00),(340,38,2,2,2,'SAL-128',1.00,40.00,39.00,'2026-11-23 13:40:14','Administrador','Salida automÃ¡tica por Factura POS #76',82,1.00,1.00,50.00,0.00,50.00,189,40.00,39.00),(341,38,2,2,2,'SAL-129',2.00,39.00,37.00,'2026-11-23 13:40:49','Administrador','Salida automÃ¡tica por Factura POS #77',82,1.00,2.00,100.00,0.00,100.00,189,39.00,37.00),(342,2,1,2,2,'SAL-131',1.00,5.00,4.00,'2026-11-23 14:54:12','SISTEMA','Salida por Traslado de Inventario #5. ',62,1.00,1.00,75.95,0.00,75.95,187,5.00,4.00),(343,2,2,1,1,'ENT-71',1.00,0.00,1.00,'2026-11-23 14:54:12','SISTEMA','Entrada por Traslado de Mercancia #5. ',62,1.00,1.00,75.95,0.00,75.95,187,0.00,1.00),(344,2,1,2,2,'SAL-132',4.00,4.00,0.00,'2026-11-23 14:54:46','SISTEMA','Salida por Traslado de Inventario #6. ',62,1.00,4.00,303.80,0.00,303.80,187,4.00,0.00),(345,2,2,1,1,'ENT-72',4.00,1.00,5.00,'2026-11-23 14:54:46','SISTEMA','Entrada por Traslado de Mercancia #6. ',62,1.00,4.00,303.80,0.00,303.80,187,1.00,5.00),(346,2,2,2,2,'SAL-133',1.00,5.00,4.00,'2026-11-23 14:55:23','Administrador','Salida automÃ¡tica por Factura POS #79',62,1.00,1.00,75.95,0.00,75.95,187,5.00,4.00),(347,40,2,1,1,'ENT-73',50.00,0.00,50.00,'2026-11-23 16:29:44','SISTEMA','Entrada por Recepcion de Mercancia #22. compra yuca',84,1.00,50.00,1250.00,0.00,1250.00,190,0.00,50.00),(348,40,2,2,2,'SAL-134',3.00,50.00,47.00,'2026-11-23 16:36:25','Administrador','Salida automÃ¡tica por Factura POS #80',84,1.00,3.00,75.00,0.00,75.00,190,50.00,47.00),(349,27,1,1,1,'ENT-74',200.00,0.00,200.00,'2026-11-23 16:49:39','SISTEMA','Entrada por Recepcion de Mercancia #25. CONTADO',87,1.00,200.00,2000.00,0.00,2000.00,NULL,NULL,NULL),(350,27,1,2,2,'SAL-138',20.00,200.00,180.00,'2026-11-23 16:51:34','SISTEMA','Salida por Traslado de Inventario #7. ',87,1.00,20.00,10.00,0.00,10.00,NULL,NULL,NULL),(351,27,2,1,1,'ENT-75',20.00,0.00,20.00,'2026-11-23 16:51:34','SISTEMA','Entrada por Traslado de Mercancia #7. ',87,1.00,20.00,10.00,0.00,10.00,NULL,NULL,NULL),(352,27,2,2,2,'SAL-139',4.00,20.00,16.00,'2026-11-23 16:52:57','Administrador','Salida automÃ¡tica por Factura POS #84',87,1.00,4.00,40.00,0.00,40.00,NULL,NULL,NULL),(353,27,2,2,2,'SAL-140',2.00,16.00,14.00,'2026-11-23 17:04:57','Administrador','Salida automÃ¡tica por Factura POS #85',87,1.00,2.00,20.00,0.00,20.00,NULL,NULL,NULL),(354,40,2,2,2,'SAL-141',2.00,47.00,45.00,'2026-11-23 17:36:36','Administrador','Salida automÃ¡tica por Factura POS #86',84,1.00,2.00,50.00,0.00,50.00,190,47.00,45.00),(355,40,2,2,2,'SAL-142',1.00,45.00,44.00,'2026-11-23 17:37:24','Administrador','Salida automÃ¡tica por Factura POS #87',84,1.00,1.00,25.00,0.00,25.00,190,45.00,44.00),(356,27,2,2,2,'SAL-143',1.00,14.00,13.00,'2026-11-23 17:43:54','Administrador','Salida automÃ¡tica por Factura POS #88',87,1.00,1.00,10.00,0.00,10.00,NULL,NULL,NULL),(357,38,2,2,2,'SAL-144',1.00,37.00,36.00,'2026-11-24 14:01:48','Administrador','Salida automÃ¡tica por Factura POS #89',82,1.00,1.00,50.00,0.00,50.00,189,37.00,36.00),(358,27,2,2,2,'SAL-145',10.00,13.00,3.00,'2026-11-24 14:02:33','Administrador','Salida automÃ¡tica por Factura POS #90',87,1.00,10.00,100.00,0.00,100.00,NULL,NULL,NULL),(359,27,2,2,2,'SAL-146',1.00,3.00,2.00,'2026-11-24 14:04:54','Administrador','Salida automÃ¡tica por Factura POS #91',87,1.00,1.00,10.00,0.00,10.00,NULL,NULL,NULL),(360,38,2,2,2,'SAL-147',1.00,36.00,35.00,'2026-11-24 14:05:21','Administrador','Salida automÃ¡tica por Factura POS #92',82,1.00,1.00,50.00,0.00,50.00,189,36.00,35.00),(361,2,1,1,1,'ENT-76',3.00,0.00,3.00,'2026-11-25 11:40:54','SISTEMA','Entrada por Ajuste de Inventario #20. Conteo cÃ­clico #1 (sobrante)',62,1.00,3.00,227.85,0.00,227.85,191,0.00,3.00),(362,38,1,1,1,'ENT-76',33.00,3.00,36.00,'2026-11-25 11:40:55','SISTEMA','Entrada por Ajuste de Inventario #20. Conteo cÃ­clico #1 (sobrante)',82,1.00,33.00,1650.00,0.00,1650.00,192,0.00,33.00),(363,37,1,2,2,'SAL-148',13.00,20.00,7.00,'2026-11-25 11:40:55','SISTEMA','Salida por Ajuste de Inventario #21. Conteo cÃ­clico #1 (faltante)',80,1.00,13.00,2600.00,0.00,2600.00,NULL,NULL,NULL),(364,2,2,2,2,'SAL-149',4.00,4.00,0.00,'2026-11-25 12:44:19','Administrador','Salida automÃ¡tica por Factura POS #93',62,1.00,4.00,303.80,0.00,303.80,187,4.00,0.00),(365,2,1,2,2,'SAL-150',3.00,3.00,0.00,'2026-11-25 17:24:05','SISTEMA','Salida por Traslado de Inventario #8. ',62,1.00,3.00,227.85,0.00,227.85,191,3.00,0.00),(366,2,2,1,1,'ENT-77',3.00,0.00,3.00,'2026-11-25 17:24:05','SISTEMA','Entrada por Traslado de Mercancia #8. ',62,1.00,3.00,227.85,0.00,227.85,191,0.00,3.00),(367,37,1,2,2,'SAL-151',7.00,7.00,0.00,'2026-11-26 14:16:29','SISTEMA','Salida por Traslado de Inventario #9. ReposiciÃ³n del mostrador',80,1.00,7.00,1400.00,0.00,1400.00,NULL,NULL,NULL),(368,27,1,2,2,'SAL-151',38.00,180.00,142.00,'2026-11-26 14:16:29','SISTEMA','Salida por Traslado de Inventario #9. ReposiciÃ³n del mostrador',87,1.00,38.00,380.00,0.00,380.00,NULL,NULL,NULL),(369,37,2,1,1,'ENT-78',7.00,7.00,14.00,'2026-11-26 14:16:29','SISTEMA','Entrada por Traslado de Mercancia #9. ReposiciÃ³n del mostrador',80,1.00,7.00,1400.00,0.00,1400.00,NULL,NULL,NULL),(370,27,2,1,1,'ENT-78',38.00,2.00,40.00,'2026-11-26 14:16:29','SISTEMA','Entrada por Traslado de Mercancia #9. ReposiciÃ³n del mostrador',87,1.00,38.00,380.00,0.00,380.00,NULL,NULL,NULL),(371,37,2,2,2,'SAL-152',4.00,14.00,10.00,'2026-11-26 15:47:43','Administrador','Salida automÃ¡tica por Factura POS #94',80,1.00,4.00,800.00,0.00,800.00,NULL,NULL,NULL),(372,27,2,2,2,'SAL-153',20.00,40.00,20.00,'2026-11-26 15:49:07','Administrador','Salida automÃ¡tica por Factura POS #95',87,1.00,20.00,200.00,0.00,200.00,NULL,NULL,NULL),(373,27,1,2,2,'SAL-154',20.00,142.00,122.00,'2026-11-26 17:37:51','SISTEMA','Salida por Merma de Inventario #1. ',87,1.00,20.00,200.00,0.00,200.00,NULL,NULL,NULL),(374,38,1,2,2,'SAL-155',5.00,36.00,31.00,'2026-11-26 17:39:54','SISTEMA','Salida por Merma de Inventario #2. ',82,1.00,5.00,250.00,0.00,250.00,192,33.00,28.00),(375,27,2,2,2,'SAL-156',1.00,20.00,19.00,'2026-11-27 15:10:41','SISTEMA','Salida por Merma de Inventario #3. ',87,1.00,1.00,10.00,0.00,10.00,NULL,NULL,NULL),(376,27,1,1,1,'ENT-79',20.00,122.00,142.00,'2026-11-27 15:19:15','ADMIN','Reverso por anulaciÃ³n de la merma #1. error en el proceso',87,1.00,20.00,200.00,0.00,200.00,NULL,NULL,NULL),(377,27,1,2,2,'SAL-157',20.00,142.00,122.00,'2026-11-27 15:49:04','SISTEMA','Salida por Traslado de Inventario #10. ',87,1.00,20.00,200.00,0.00,200.00,NULL,NULL,NULL),(378,27,2,1,1,'ENT-80',20.00,19.00,39.00,'2026-11-27 15:49:04','SISTEMA','Entrada por Traslado de Mercancia #10. ',87,1.00,20.00,200.00,0.00,200.00,NULL,NULL,NULL),(379,27,1,2,2,'SAL-158',1.00,122.00,121.00,'2026-11-27 15:51:28','SISTEMA','Salida por Ajuste de Inventario #22. reducion',87,1.00,1.00,10.00,0.00,10.00,NULL,NULL,NULL),(380,27,1,2,2,'SAL-159',20.00,121.00,101.00,'2026-11-27 15:53:18','SISTEMA','Salida por Ajuste de Inventario #23. aumento',87,1.00,20.00,200.00,0.00,200.00,NULL,NULL,NULL),(381,27,1,1,1,'ENT-81',40.00,101.00,141.00,'2026-11-27 15:59:42','SISTEMA','Entrada por Ajuste de Inventario #24. aumento de 2',87,1.00,40.00,400.00,0.00,400.00,NULL,NULL,NULL),(382,9,1,1,1,'ENT-82',48.00,0.00,48.00,'2026-12-01 17:04:37','SISTEMA','Entrada por Recepcion de Mercancia #26. compra',92,1.00,48.00,2640.00,0.00,2640.00,NULL,NULL,NULL),(383,9,1,2,2,'SAL-161',48.00,48.00,0.00,'2026-12-01 17:05:01','SISTEMA','Salida por Traslado de Inventario #11. ',92,1.00,48.00,2640.00,0.00,2640.00,NULL,NULL,NULL),(384,9,2,1,1,'ENT-83',48.00,0.00,48.00,'2026-12-01 17:05:01','SISTEMA','Entrada por Traslado de Mercancia #11. ',92,1.00,48.00,2640.00,0.00,2640.00,NULL,NULL,NULL),(385,9,2,2,2,'SAL-162',12.00,48.00,36.00,'2026-12-01 17:07:37','Administrador','Salida automÃ¡tica por Factura POS #97',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(386,9,2,2,2,'SAL-163',12.00,36.00,24.00,'2026-12-01 17:10:20','Administrador','Salida automÃ¡tica por Factura POS #98',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(387,9,2,2,2,'SAL-164',12.00,24.00,12.00,'2026-12-01 17:44:32','Administrador','Salida automÃ¡tica por Factura POS #99',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(388,9,2,2,2,'SAL-165',5.00,12.00,7.00,'2026-12-01 17:45:57','Administrador','Salida automÃ¡tica por Factura POS #100',92,1.00,5.00,275.00,0.00,275.00,NULL,NULL,NULL),(389,9,1,1,1,'ENT-84',5.00,0.00,5.00,'2026-12-02 17:54:12','SISTEMA','Entrada por Recepcion de Mercancia #27. envase',92,1.00,5.00,275.00,0.00,275.00,NULL,NULL,NULL),(390,9,1,1,1,'ENT-85',3.00,5.00,8.00,'2026-12-02 17:56:04','SISTEMA','Entrada por Recepcion de Mercancia #28. qqweqeq',92,1.00,3.00,165.00,0.00,165.00,NULL,NULL,NULL),(391,9,1,1,1,'ENT-86',60.00,8.00,68.00,'2026-12-03 08:18:04','SISTEMA','Entrada por Recepcion de Mercancia #29. prueba',92,1.00,60.00,3300.00,0.00,3300.00,NULL,NULL,NULL),(392,27,1,1,1,'ENT-87',100.00,141.00,241.00,'2026-12-03 08:21:47','SISTEMA','Entrada por Recepcion de Mercancia #30. ewrw',87,1.00,100.00,1000.00,0.00,1000.00,NULL,NULL,NULL),(393,9,1,2,2,'SAL-166',24.00,68.00,44.00,'2026-12-03 11:28:48','SISTEMA','Salida por Traslado de Inventario #12. rwere',92,1.00,24.00,1320.00,0.00,1320.00,NULL,NULL,NULL),(394,9,2,1,1,'ENT-88',24.00,7.00,31.00,'2026-12-03 11:28:48','SISTEMA','Entrada por Traslado de Mercancia #12. rwere',92,1.00,24.00,1320.00,0.00,1320.00,NULL,NULL,NULL),(395,9,2,2,2,'SAL-167',24.00,31.00,7.00,'2026-12-03 11:30:24','Administrador','Salida automÃ¡tica por Factura POS #101',92,1.00,24.00,1320.00,0.00,1320.00,NULL,NULL,NULL),(396,9,1,2,2,'SAL-168',12.00,44.00,32.00,'2026-12-03 11:32:44','SISTEMA','Salida por Traslado de Inventario #13. ',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(397,9,2,1,1,'ENT-89',12.00,7.00,19.00,'2026-12-03 11:32:44','SISTEMA','Entrada por Traslado de Mercancia #13. ',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(398,9,2,2,2,'SAL-169',12.00,19.00,7.00,'2026-12-03 11:35:42','Administrador','Salida automÃ¡tica por Factura POS #102',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(399,9,2,1,1,'ENT-90',24.00,7.00,31.00,'2026-12-03 13:56:54','Administrador','Entrada por anulacion de venta #101. ',92,1.00,24.00,1320.00,0.00,1320.00,NULL,NULL,NULL),(400,9,2,2,2,'SAL-170',1.00,31.00,30.00,'2026-12-03 13:58:34','Administrador','Salida automÃ¡tica por Factura POS #103',92,1.00,1.00,55.00,0.00,55.00,NULL,NULL,NULL),(401,9,1,1,1,'ENT-91',240.00,32.00,272.00,'2026-12-03 14:31:07','SISTEMA','Entrada por Recepcion de Mercancia #32. presidente',92,1.00,240.00,13200.00,0.00,13200.00,NULL,NULL,NULL),(402,9,1,2,2,'SAL-171',48.00,272.00,224.00,'2026-12-03 14:31:32','SISTEMA','Salida por Traslado de Inventario #14. ',92,1.00,48.00,2640.00,0.00,2640.00,NULL,NULL,NULL),(403,9,2,1,1,'ENT-92',48.00,30.00,78.00,'2026-12-03 14:31:32','SISTEMA','Entrada por Traslado de Mercancia #14. ',92,1.00,48.00,2640.00,0.00,2640.00,NULL,NULL,NULL),(404,9,2,2,2,'SAL-172',24.00,78.00,54.00,'2026-12-03 14:33:41','Administrador','Salida automÃ¡tica por Factura POS #104',92,1.00,24.00,1320.00,0.00,1320.00,NULL,NULL,NULL),(405,9,2,2,2,'SAL-173',12.00,54.00,42.00,'2026-12-03 14:35:07','Administrador','Salida automÃ¡tica por Factura POS #105',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(406,38,2,2,2,'SAL-174',1.00,35.00,34.00,'2026-12-03 14:40:57','Administrador','Salida automÃ¡tica por Factura POS #106',82,1.00,1.00,50.00,0.00,50.00,189,35.00,34.00),(407,27,2,2,2,'SAL-174',1.00,39.00,38.00,'2026-12-03 14:40:57','Administrador','Salida automÃ¡tica por Factura POS #106',87,1.00,1.00,10.00,0.00,10.00,NULL,NULL,NULL),(408,9,2,2,2,'SAL-175',1.00,42.00,41.00,'2026-12-03 16:25:14','Administrador','Salida automÃ¡tica por Factura POS #107',92,1.00,1.00,55.00,0.00,55.00,NULL,NULL,NULL),(409,9,2,2,2,'SAL-176',15.00,41.00,26.00,'2026-12-03 16:49:37','admin','Salida automÃ¡tica por Factura POS #108',92,1.00,15.00,825.00,0.00,825.00,NULL,NULL,NULL),(410,27,2,2,2,'SAL-177',2.00,38.00,36.00,'2026-12-03 16:51:33','admin','Salida automÃ¡tica por Factura POS #109',87,1.00,2.00,20.00,0.00,20.00,NULL,NULL,NULL),(411,9,2,1,1,'ENT-93',12.00,26.00,38.00,'2026-12-03 16:54:38','Administrador','Entrada por anulacion de venta #102. ',92,1.00,12.00,660.00,0.00,660.00,NULL,NULL,NULL),(412,38,2,2,2,'SAL-178',1.00,34.00,33.00,'2026-12-04 08:51:04','Cajero','Salida automÃ¡tica por Factura POS #114',82,1.00,1.00,50.00,0.00,50.00,189,34.00,33.00),(413,38,2,1,1,'ENT-94',1.00,33.00,34.00,'2026-12-04 08:52:25','Cajero','Entrada por anulacion de venta #114. ',82,1.00,1.00,50.00,0.00,50.00,189,33.00,34.00),(414,27,2,2,2,'SAL-179',13.00,36.00,23.00,'2026-12-04 08:53:23','Cajero','Salida automÃ¡tica por Factura POS #115',87,1.00,13.00,130.00,0.00,130.00,NULL,NULL,NULL),(415,39,2,1,1,'ENT-95',3.00,0.00,3.00,'2026-12-04 08:56:54','NINO ALMONTE','DevoluciÃ³n Total de Factura #5. Motivo: devolucion total',83,1.00,3.00,75.00,0.00,75.00,1,0.00,3.00),(416,38,1,1,1,'ENT-96',2.00,31.00,33.00,'2026-12-04 08:59:25','admin','aumento',82,1.00,2.00,100.00,0.00,100.00,193,0.00,2.00),(417,38,1,2,2,'SAL-180',1.00,33.00,32.00,'2026-12-04 08:59:52','admin','salida',82,1.00,1.00,50.00,0.00,50.00,192,28.00,27.00),(418,38,1,1,1,'ENT-97',1.00,32.00,33.00,'2026-12-04 09:00:25','admin','Entrada por Ajuste de Inventario #25. aumento',82,1.00,1.00,50.00,0.00,50.00,193,2.00,3.00),(419,2,2,2,2,'SAL-181',1.00,3.00,2.00,'2026-12-04 14:06:37','Cajero','Salida automÃ¡tica por Factura POS #116',62,1.00,1.00,75.95,0.00,75.95,191,3.00,2.00),(420,39,2,2,2,'SAL-182',1.00,3.00,2.00,'2026-12-04 14:50:10','admin','Salida automÃ¡tica por Factura POS #117',83,1.00,1.00,25.00,0.00,25.00,1,3.00,2.00),(421,39,2,2,2,'SAL-183',1.00,2.00,1.00,'2026-12-04 16:28:13','admin','Salida automÃ¡tica por Factura POS #118',83,1.00,1.00,25.00,0.00,25.00,1,2.00,1.00),(422,38,2,2,2,'SAL-183',1.00,34.00,33.00,'2026-12-04 16:28:13','admin','Salida automÃ¡tica por Factura POS #118',82,1.00,1.00,50.00,0.00,50.00,189,34.00,33.00);
/*!40000 ALTER TABLE `movimiento_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `movimientos_caja`
--

DROP TABLE IF EXISTS `movimientos_caja`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimientos_caja` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `caja_turno` bigint NOT NULL,
  `tipo` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `monto` decimal(12,2) NOT NULL,
  `descripcion` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_hora` datetime NOT NULL,
  `usuario` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_movimiento_caja_turno` (`caja_turno`),
  CONSTRAINT `fk_movimiento_caja_turno` FOREIGN KEY (`caja_turno`) REFERENCES `caja_turno` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=99 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `movimientos_caja`
--

LOCK TABLES `movimientos_caja` WRITE;
/*!40000 ALTER TABLE `movimientos_caja` DISABLE KEYS */;
INSERT INTO `movimientos_caja` VALUES (1,1,'POS_PAGO_PROVEEDOR',-590.00,'Egreso por compra #2 Recibo de Egreso #1','2026-11-17 10:09:47','admin'),(2,1,'POS_VENTA',70.00,'Ingreso por venta #2 Recibo de Ingreso #1','2026-11-17 10:16:22','Administrador'),(3,1,'POS_PAGO_PROVEEDOR',-7080.00,'Egreso por compra #3 Recibo de Egreso #2','2026-11-17 10:18:02','admin'),(4,1,'POS_DELIVERY',70.00,'LiquidaciÃ³n delivery #1 - Motorista: RAMON ALMONTE. Esperado RD$ 70.00, efectivo RD$ 70','2026-11-17 10:22:35','Admin'),(5,1,'POS_COBRO_CXC',250.00,'Cobro a cliente MAXIMILIANO ALMONTE RODRIGUEZ - Recibo de Ingreso #3','2026-11-17 10:25:13','Admin'),(6,1,'POS_PAGO_PROVEEDOR',-177.00,'Egreso por compra #4 Recibo de Egreso #3','2026-11-17 11:44:19','admin'),(11,1,'POS_VENTA',35.00,'Ingreso por venta #6 Recibo de Ingreso #4','2026-11-17 17:53:19','Administrador'),(16,1,'POS_VENTA',35.00,'Ingreso por venta #7 Recibo de Ingreso #5','2026-11-18 15:12:34','Administrador'),(17,1,'POS_DELIVERY',70.00,'LiquidaciÃ³n delivery #2 - Motorista: RAMON ALMONTE. Esperado RD$ 70.00, efectivo RD$ 70','2026-11-18 15:21:05','Admin'),(26,1,'POS_VENTA',320.00,'Ingreso por venta #9 Recibo de Ingreso #7','2026-11-19 14:39:51','Administrador'),(27,1,'POS_VENTA',285.00,'Ingreso por venta #11 Recibo de Ingreso #8','2026-11-19 15:06:35','Administrador'),(28,1,'POS_ANULACION_VENTA',-285.00,'AnulaciÃ³n de Venta #11. Motivo: prueba 01','2026-11-19 15:07:45','Administrador'),(45,1,'POS_VENTA',70.00,'Ingreso por venta #21 Recibo de Ingreso #9','2026-11-19 16:58:13','Administrador'),(46,1,'POS_VENTA',35.00,'Ingreso por venta #27 Recibo de Ingreso #10','2026-11-19 17:21:04','Administrador'),(47,1,'POS_VENTA',70.00,'Ingreso por venta #29 Recibo de Ingreso #11','2026-11-19 17:47:36','Administrador'),(48,1,'POS_PAGO_PROVEEDOR',-500.00,'Egreso por compra #54 Recibo de Egreso #44','2026-11-20 08:26:55','admin'),(49,1,'POS_VENTA',70.00,'Ingreso por venta #33 Recibo de Ingreso #12','2026-11-20 08:39:08','Administrador'),(50,1,'POS_VENTA',70.00,'Ingreso por venta #34 Recibo de Ingreso #13','2026-11-20 08:39:43','Administrador'),(51,1,'POS_ANULACION_VENTA',-70.00,'AnulaciÃ³n de Venta #34. Motivo: prueba','2026-11-20 08:40:00','Administrador'),(52,1,'POS_VENTA',70.00,'Ingreso por venta #36 Recibo de Ingreso #14','2026-11-20 10:21:07','Administrador'),(53,1,'POS_VENTA',70.00,'Ingreso por venta #41 Recibo de Ingreso #15','2026-11-20 11:02:01','Administrador'),(54,1,'POS_VENTA',35.00,'Ingreso por venta #61 Recibo de Ingreso #16','2026-11-20 15:58:36','Administrador'),(55,2,'POS_VENTA',70.00,'Ingreso por venta #66 Recibo de Ingreso #17','2026-11-20 16:45:19','Administrador'),(56,3,'POS_VENTA',140.00,'Ingreso por venta #70 Recibo de Ingreso #18','2026-11-23 10:08:22','Administrador'),(57,3,'POS_DELIVERY',385.00,'LiquidaciÃ³n delivery #5 - Motorista: RAMON ALMONTE. Esperado RD$ 385.00, efectivo RD$ 385.00','2026-11-23 10:27:24','Admin'),(58,3,'POS_DELIVERY',20.00,'LiquidaciÃ³n delivery #6 - Motorista: carlos rodriguez. Esperado RD$ 35.00, efectivo RD$ 20, faltante RD$ 15.00 (cargado al motorista)','2026-11-23 10:28:12','Admin'),(59,3,'POS_ABONO_MOTORISTA',15.00,'Abono motorista carlos rodriguez #2 - Abono a faltantes: Pago completo','2026-11-23 11:34:46','Admin'),(60,3,'POS_VENTA',70.00,'Ingreso por venta #74 Recibo de Ingreso #29','2026-11-23 13:27:50','Administrador'),(61,3,'POS_VENTA',70.00,'Ingreso por venta #75 Recibo de Ingreso #30','2026-11-23 13:28:21','Administrador'),(62,3,'POS_VENTA',70.00,'Ingreso por venta #76 Recibo de Ingreso #31','2026-11-23 13:40:14','Administrador'),(63,3,'POS_PAGO_PROVEEDOR',-1250.00,'Egreso por compra #55 Recibo de Egreso #45','2026-11-23 16:29:43','admin'),(64,3,'POS_FONDO_EXTRA',10000.00,'Fondo extra: FONDO EXTRA PARA COMPRAR','2026-11-23 16:49:30','Administrador'),(65,3,'POS_PAGO_PROVEEDOR',-2360.00,'Egreso por compra #58 Recibo de Egreso #46','2026-11-23 16:49:39','admin'),(66,3,'POS_VENTA',60.00,'Ingreso por venta #84 Recibo de Ingreso #32','2026-11-23 16:52:57','Administrador'),(67,3,'POS_VENTA',70.00,'Ingreso por venta #86 Recibo de Ingreso #33','2026-11-23 17:36:36','Administrador'),(68,3,'POS_VENTA',35.00,'Ingreso por venta #87 Recibo de Ingreso #34','2026-11-23 17:37:24','Administrador'),(69,3,'POS_VENTA',15.00,'Ingreso por venta #88 Recibo de Ingreso #35','2026-11-23 17:43:54','Administrador'),(70,3,'POS_VENTA',70.00,'Ingreso por venta #89 Recibo de Ingreso #36','2026-11-24 14:01:48','Administrador'),(71,3,'POS_VENTA',280.00,'Ingreso por venta #93 Recibo de Ingreso #37','2026-11-25 12:44:19','Administrador'),(72,3,'POS_VENTA',1000.00,'Ingreso por venta #94 Recibo de Ingreso #38','2026-11-26 15:47:43','Administrador'),(73,3,'POS_VENTA',300.00,'Ingreso por venta #95 Recibo de Ingreso #39','2026-11-26 15:49:07','Administrador'),(74,3,'POS_PAGO_PROVEEDOR',-3115.20,'Egreso por compra #59 Recibo de Egreso #47','2026-12-01 17:04:37','admin'),(75,3,'POS_VENTA',900.00,'Ingreso por venta #97 Recibo de Ingreso #40','2026-12-01 17:07:37','Administrador'),(76,3,'POS_VENTA',1200.00,'Ingreso por venta #98 Recibo de Ingreso #41','2026-12-01 17:10:20','Administrador'),(77,3,'POS_VENTA',1200.00,'Ingreso por venta #99 Recibo de Ingreso #42','2026-12-01 17:44:32','Administrador'),(78,3,'POS_VENTA',375.00,'Ingreso por venta #100 Recibo de Ingreso #43','2026-12-01 17:45:57','Administrador'),(79,3,'POS_DEVOLUCION_DEPOSITO',-300.00,'DevoluciÃ³n de depÃ³sito: 1 Casco de cerveza','2026-12-01 17:52:38','Administrador'),(80,3,'POS_PAGO_PROVEEDOR',-324.50,'Egreso por compra #60 Recibo de Egreso #48','2026-12-02 17:54:12','admin'),(81,3,'POS_PAGO_PROVEEDOR',-194.70,'Egreso por compra #61 Recibo de Egreso #49','2026-12-02 17:56:04','admin'),(82,3,'POS_PAGO_PROVEEDOR',-3894.00,'Egreso por compra #62 Recibo de Egreso #50','2026-12-03 08:18:04','admin'),(83,3,'POS_PAGO_PROVEEDOR',-1180.00,'Egreso por compra #63 Recibo de Egreso #51','2026-12-03 08:21:47','admin'),(84,3,'POS_VENTA',75.00,'Ingreso por venta #103 Recibo de Ingreso #44','2026-12-03 13:58:34','Administrador'),(85,3,'POS_FONDO_EXTRA',100000.00,'Fondo extra: para compra de cervesa presidente','2026-12-03 14:30:55','Administrador'),(86,3,'POS_PAGO_PROVEEDOR',-15576.00,'Egreso por compra #65 Recibo de Egreso #52','2026-12-03 14:31:06','admin'),(87,3,'POS_DELIVERY',3460.00,'LiquidaciÃ³n delivery #7 - Motorista: RAMON ALMONTE. Esperado RD$ 3460.00, efectivo RD$ 3460','2026-12-03 14:38:25','Admin'),(88,3,'POS_DELIVERY',300.00,'LiquidaciÃ³n delivery #8 - Motorista: JOSE CARRAZCO. Esperado RD$ 330.00, efectivo RD$ 300, faltante RD$ 30.00 (cargado al motorista)','2026-12-03 14:41:47','Admin'),(89,3,'POS_VENTA',75.00,'Ingreso por venta #107 Recibo de Ingreso #57','2026-12-03 16:25:14','Administrador'),(90,4,'POS_VENTA',1125.00,'Ingreso por venta #108 Recibo de Ingreso #58','2026-12-03 16:49:37','admin'),(91,4,'POS_FONDO_EXTRA',1200.00,'Fondo extra: dinero extra','2026-12-03 16:53:46','admin'),(92,5,'POS_VENTA',70.00,'Ingreso por venta #114 Recibo de Ingreso #59','2026-12-04 08:51:04','Cajero'),(93,5,'POS_ANULACION_VENTA',-70.00,'AnulaciÃ³n de Venta #114. Motivo: prueba','2026-12-04 08:52:25','NINO ALMONTE'),(94,5,'POS_COBRO_CXC',105.00,'Cobro a cliente MAXIMILIANO ALMONTE RODRIGUEZ - Recibo de Ingreso #60','2026-12-04 08:55:15','Cajero'),(95,6,'POS_VENTA',70.00,'Ingreso por venta #116 Recibo de Ingreso #61','2026-12-04 14:06:37','Cajero'),(96,6,'POS_PAGO_PROVEEDOR',-150.00,'Pago a proveedor TeÃ³filo Antonio RodrÃ­guez Recibo de Egreso #53','2026-12-04 14:21:11','admin'),(97,6,'POS_ANULACION_PAGO_PROVEEDOR',150.00,'AnulaciÃ³n Recibo de Egreso #53. Motivo: Prueba de anular','2026-12-04 14:21:30','admin'),(98,6,'POS_VENTA',35.00,'Ingreso por venta #117 Recibo de Ingreso #62','2026-12-04 14:50:10','admin');
/*!40000 ALTER TABLE `movimientos_caja` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orden_de_compra`
--

DROP TABLE IF EXISTS `orden_de_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orden_de_compra` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date DEFAULT NULL,
  `numero` varchar(25) DEFAULT NULL,
  `proveedor` int DEFAULT NULL,
  `nombre_proveedor` varchar(100) DEFAULT NULL,
  `rnc` varchar(45) DEFAULT NULL,
  `fecha_de_entrega` date DEFAULT NULL,
  `comentario` varchar(255) DEFAULT NULL,
  `moneda` int DEFAULT NULL,
  `subtotal` decimal(12,2) DEFAULT '0.00',
  `total_impuesto` decimal(12,2) DEFAULT '0.00',
  `total_descuento` decimal(12,2) DEFAULT '0.00',
  `total` decimal(12,2) DEFAULT '0.00',
  `anulada` bit(1) DEFAULT b'0',
  `estado` varchar(10) DEFAULT 'PENDIENTE',
  `usuario` int DEFAULT NULL,
  `autorizada` bit(1) DEFAULT b'0',
  `fecha_autorizacion` timestamp NULL DEFAULT NULL,
  `fecha_anulada` timestamp NULL DEFAULT NULL,
  `autorizador` int DEFAULT NULL,
  `nombre_autorizador` varchar(45) DEFAULT NULL,
  `plazo` int DEFAULT NULL,
  `completada` varchar(4) DEFAULT 'NO',
  `total_itbis` decimal(12,2) DEFAULT '0.00',
  `total_a_pagar` decimal(12,2) DEFAULT '0.00',
  `tipo_compra` int DEFAULT NULL,
  `total_isr` decimal(12,2) DEFAULT '0.00',
  `otros_impuesto` decimal(12,2) DEFAULT '0.00',
  `facturada` tinyint(1) NOT NULL DEFAULT '0',
  `fecha_facturada` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `fecha_registro` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `secuencia_documento` int DEFAULT NULL,
  `cotizacion` int DEFAULT NULL,
  `solicitud` int DEFAULT NULL,
  `nombre_solicitante` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_orden_compra_moneda_idx` (`moneda`) USING BTREE,
  KEY `fk_orden_compra_plazo` (`plazo`) USING BTREE,
  KEY `FK_jwp029osbbatkch2lrajci0je` (`tipo_compra`),
  KEY `fk_orden_compra_proveedor_idx` (`proveedor`),
  CONSTRAINT `FK_jwp029osbbatkch2lrajci0je` FOREIGN KEY (`tipo_compra`) REFERENCES `tipo_compra` (`codigo`),
  CONSTRAINT `fk_orden_compra_moneda` FOREIGN KEY (`moneda`) REFERENCES `moneda` (`codigo`),
  CONSTRAINT `fk_orden_compra_plazo` FOREIGN KEY (`plazo`) REFERENCES `plazo` (`codigo`),
  CONSTRAINT `fk_orden_compra_proveedor` FOREIGN KEY (`proveedor`) REFERENCES `proveedor` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orden_de_compra`
--

LOCK TABLES `orden_de_compra` WRITE;
/*!40000 ALTER TABLE `orden_de_compra` DISABLE KEYS */;
/*!40000 ALTER TABLE `orden_de_compra` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `permiso_rol`
--

DROP TABLE IF EXISTS `permiso_rol`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `permiso_rol` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `rol` varchar(20) NOT NULL,
  `permiso` varchar(40) NOT NULL,
  `permitido` bit(1) NOT NULL,
  `actualizado_por` varchar(60) DEFAULT NULL,
  `fecha_actualizacion` datetime DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_permiso_rol` (`rol`,`permiso`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `permiso_rol`
--

LOCK TABLES `permiso_rol` WRITE;
/*!40000 ALTER TABLE `permiso_rol` DISABLE KEYS */;
/*!40000 ALTER TABLE `permiso_rol` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `plazo`
--

DROP TABLE IF EXISTS `plazo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `plazo` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(100) DEFAULT NULL,
  `dias` int NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `plazo`
--

LOCK TABLES `plazo` WRITE;
/*!40000 ALTER TABLE `plazo` DISABLE KEYS */;
INSERT INTO `plazo` VALUES (1,'7 DÃƒÂ­as',7),(2,'10 DÃƒÂ­as',10),(3,'15 DÃƒÂ­as',15),(4,'30 DÃƒÂ­as',30),(5,'45 DÃƒÂ­as',45),(6,'60 DÃƒÂ­as',60),(7,'120 DÃƒÂ­as',120),(8,'1 DÃƒÂ­a',1),(9,'A presentacion',0),(10,'Contado',0),(11,'semanal',3);
/*!40000 ALTER TABLE `plazo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `proveedor`
--

DROP TABLE IF EXISTS `proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `proveedor` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `rnc` varchar(45) DEFAULT NULL,
  `nombre` varchar(150) DEFAULT NULL,
  `direccion` text,
  `telefono` varchar(45) DEFAULT NULL,
  `email` varchar(45) DEFAULT NULL,
  `contacto` varchar(100) DEFAULT NULL,
  `celular` varchar(45) DEFAULT NULL,
  `fax` varchar(45) DEFAULT NULL,
  `limite_credito` decimal(12,2) DEFAULT NULL,
  `plazo` int DEFAULT NULL,
  `cuenta_contable` varchar(45) DEFAULT NULL,
  `web` varchar(50) DEFAULT NULL,
  `tipo_suplidor` int DEFAULT NULL,
  `fecha_cracion` datetime DEFAULT NULL,
  `creado_por` varchar(80) DEFAULT NULL,
  `fecha_actualizacion` datetime DEFAULT NULL,
  `habilitado` bit(1) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `FK9CA22D1C963F1D1` (`plazo`) USING BTREE,
  KEY `fk_suplidor_tipo_suplidor` (`tipo_suplidor`) USING BTREE,
  CONSTRAINT `proveedor_ibfk_3` FOREIGN KEY (`plazo`) REFERENCES `plazo` (`codigo`),
  CONSTRAINT `proveedor_ibfk_4` FOREIGN KEY (`tipo_suplidor`) REFERENCES `tipo_suplidor` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=386 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `proveedor`
--

LOCK TABLES `proveedor` WRITE;
/*!40000 ALTER TABLE `proveedor` DISABLE KEYS */;
INSERT INTO `proveedor` VALUES (3,'03400098236','Maximilino Rosario','santiagoGeneral Luperon No.66 Mao, Valverde','809-563-8745','N/A','','809-572-4721',NULL,NULL,7,NULL,NULL,2,'2026-12-04 14:26:22',NULL,'2026-12-04 14:26:22',_binary ''),(4,'n/a','Repuestos de Madera Torres EstÃ©vez','Alto de cana, Santiago RodrÃ­guez, RD','809-994-9963','n/a','','',NULL,NULL,9,NULL,NULL,2,NULL,NULL,NULL,_binary ''),(5,'03400050799','REPUESTOS MAO Y/O RAFAEL TRUMAN DOMINGUEZ','Av. Estanilao Reyes No.24 Mao','8095723240','info@repuestosmao.com','','n/a',NULL,NULL,10,NULL,NULL,1,NULL,NULL,NULL,_binary ''),(6,'8095726258','Repestos Usados NIdIo','J Amaro SÃ¡nchez #102, Mao Valverde, Rep. Dom.','8095726258','N/A','N/A','n/a',NULL,NULL,10,NULL,NULL,2,NULL,NULL,NULL,_binary ''),(7,'109011002','Comserva, SRL','Ave. Estanilao Reyes No. 2, Mao, Rep. Dom.','8095723736','N/A','Comserva','N/A',NULL,NULL,6,NULL,NULL,1,NULL,NULL,NULL,_binary ''),(8,'092-0001750-8','Samuel GrullÃ³n','','','','','',NULL,NULL,7,NULL,NULL,2,NULL,NULL,NULL,_binary ''),(9,'04600230702','Clarisol TinÃ©o','CenovÃ­','','','Miche Malivert-Nicolas EstÃ©vez','',NULL,NULL,7,NULL,NULL,2,NULL,NULL,NULL,_binary ''),(10,'04600156642','TeÃ³filo Antonio RodrÃ­guez','','','','','04600156642',NULL,NULL,9,NULL,NULL,2,NULL,NULL,NULL,_binary ''),(11,'101001577','CLARO','','809-220-1111','','','',NULL,NULL,5,NULL,NULL,1,NULL,NULL,NULL,_binary ''),(385,'0340012141','MAXIMILIANO ALMONTE RODRIGUEZ','las colinas',NULL,NULL,NULL,'8092807944',NULL,NULL,5,NULL,NULL,1,'2026-10-19 16:50:22',NULL,'2026-10-19 16:50:22',_binary '\0');
/*!40000 ALTER TABLE `proveedor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `recepcion_mercancia`
--

DROP TABLE IF EXISTS `recepcion_mercancia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `recepcion_mercancia` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` datetime NOT NULL,
  `tipo_documento` int NOT NULL,
  `numero_documento` varchar(50) NOT NULL,
  `nombre_documento` varchar(50) NOT NULL,
  `proveedor` int NOT NULL,
  `nombre_proveedor` varchar(150) DEFAULT NULL,
  `comentario` text NOT NULL,
  `subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_itbis` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total` decimal(12,2) NOT NULL DEFAULT '0.00',
  `estado_documento` int NOT NULL,
  `nombre_estado` varchar(20) NOT NULL,
  `usuario` int NOT NULL,
  `nombre_usuario` varchar(120) NOT NULL,
  `almacen` int DEFAULT NULL,
  `orden_compra` int DEFAULT NULL,
  `numero_oc` varchar(20) DEFAULT NULL,
  `condicion_pago` int DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_recepcion_proveedor_idx` (`proveedor`),
  KEY `fk_recepcion_tipo_documento_idx` (`tipo_documento`),
  KEY `fk_recepcion_estado_idx` (`estado_documento`),
  KEY `fk_recepcion_usuario_idx` (`usuario`),
  KEY `fk_recepcion_alm_idx` (`almacen`),
  KEY `fk_recepcion_oc_idx` (`orden_compra`),
  KEY `fk_recepcion_condpago_idx` (`condicion_pago`),
  CONSTRAINT `fk_recepcion_alm` FOREIGN KEY (`almacen`) REFERENCES `almacen` (`codigo`),
  CONSTRAINT `fk_recepcion_condpago` FOREIGN KEY (`condicion_pago`) REFERENCES `condicion_pago` (`codigo`),
  CONSTRAINT `fk_recepcion_estado` FOREIGN KEY (`estado_documento`) REFERENCES `estado_documento` (`codigo`),
  CONSTRAINT `fk_recepcion_oc` FOREIGN KEY (`orden_compra`) REFERENCES `orden_de_compra` (`codigo`),
  CONSTRAINT `fk_recepcion_proveedor` FOREIGN KEY (`proveedor`) REFERENCES `proveedor` (`codigo`),
  CONSTRAINT `fk_recepcion_tipo_documento` FOREIGN KEY (`tipo_documento`) REFERENCES `tipo_documento` (`codigo`),
  CONSTRAINT `fk_recepcion_usuario` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `recepcion_mercancia`
--

LOCK TABLES `recepcion_mercancia` WRITE;
/*!40000 ALTER TABLE `recepcion_mercancia` DISABLE KEYS */;
INSERT INTO `recepcion_mercancia` VALUES (2,'2026-11-17 00:00:00',9,'20261117','RECEPCION DE MERCANCIA',10,'TeÃ³filo Antonio RodrÃ­guez','prueba',500.00,90.00,590.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(3,'2026-11-17 00:00:00',9,'202611171','RECEPCION DE MERCANCIA',385,'MAXIMILIANO ALMONTE RODRIGUEZ','cafe',6000.00,1080.00,7080.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(4,'2026-11-17 00:00:00',9,'2021','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','compra a credito',150.00,27.00,177.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,2),(21,'2026-11-20 00:00:00',9,'5210','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','13241',500.00,0.00,500.00,2,'Recibido Parcial',1,'Admin',2,NULL,NULL,1),(22,'2026-11-23 00:00:00',9,'20261123','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','compra yuca',1250.00,0.00,1250.00,2,'Recibido Parcial',1,'Admin',2,NULL,NULL,1),(25,'2026-11-23 00:00:00',9,'4214','RECEPCION DE MERCANCIA',9,'Clarisol TinÃ©o','CONTADO',2000.00,360.00,2360.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,2),(26,'2026-12-01 00:00:00',9,'2142','RECEPCION DE MERCANCIA',385,'MAXIMILIANO ALMONTE RODRIGUEZ','compra',2640.00,475.20,3115.20,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(27,'2026-12-02 00:00:00',9,'632','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','envase',275.00,49.50,324.50,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(28,'2026-12-02 00:00:00',9,'423','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','qqweqeq',165.00,29.70,194.70,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(29,'2026-12-03 00:00:00',9,'3621','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','prueba',3300.00,594.00,3894.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(30,'2026-12-03 00:00:00',9,'542','RECEPCION DE MERCANCIA',9,'Clarisol TinÃ©o','ewrw',1000.00,180.00,1180.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1),(32,'2026-12-03 00:00:00',9,'621','RECEPCION DE MERCANCIA',8,'Samuel GrullÃ³n','presidente',13200.00,2376.00,15576.00,2,'Recibido Parcial',1,'Admin',1,NULL,NULL,1);
/*!40000 ALTER TABLE `recepcion_mercancia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `recibo_de_egreso`
--

DROP TABLE IF EXISTS `recibo_de_egreso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `recibo_de_egreso` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date DEFAULT NULL,
  `fecha_creacion` datetime DEFAULT NULL,
  `proveedor` int DEFAULT NULL,
  `nombre_proveedor` varchar(85) DEFAULT NULL,
  `concepto` text,
  `total_pagado` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_antes` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_despues` decimal(12,2) DEFAULT NULL,
  `anulado` tinyint(1) NOT NULL DEFAULT '0',
  `caja_chica` int DEFAULT NULL,
  `numero` int DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `imprimir` tinyint(1) NOT NULL,
  `usuario` int DEFAULT NULL,
  `nombre_usuario` varchar(85) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_usuario9` (`usuario`) USING BTREE,
  KEY `FK8852E758B7EB70BC` (`proveedor`) USING BTREE,
  KEY `FK8852E758A522BF30` (`usuario`) USING BTREE,
  KEY `fk_recibo_egreso_secuencia_doc` (`secuencia_documento`),
  CONSTRAINT `fk_recibo_egreso_secuencia_doc` FOREIGN KEY (`secuencia_documento`) REFERENCES `secuencia_documento` (`codigo`),
  CONSTRAINT `recibo_egreso_ibfk_1` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`),
  CONSTRAINT `recibo_egreso_ibfk_2` FOREIGN KEY (`proveedor`) REFERENCES `proveedor` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `recibo_de_egreso`
--

LOCK TABLES `recibo_de_egreso` WRITE;
/*!40000 ALTER TABLE `recibo_de_egreso` DISABLE KEYS */;
INSERT INTO `recibo_de_egreso` VALUES (1,'2026-11-17','2026-11-17 10:09:47',10,'TeÃ³filo Antonio RodrÃ­guez','Factura por recepcion de inv no.2',590.00,NULL,NULL,0,1,NULL,NULL,0,1,'admin'),(2,'2026-11-17','2026-11-17 10:18:02',385,'MAXIMILIANO ALMONTE RODRIGUEZ','Factura por recepcion de inv no.3',7080.00,NULL,NULL,0,1,NULL,NULL,0,1,'admin'),(3,'2026-11-17','2026-11-17 11:44:19',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.4',177.00,NULL,NULL,0,1,NULL,NULL,0,1,'admin'),(44,'2026-11-20','2026-11-20 08:26:55',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.21',500.00,NULL,NULL,0,1,NULL,NULL,0,1,'admin'),(45,'2026-11-23','2026-11-23 16:29:43',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.22',1250.00,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(46,'2026-11-23','2026-11-23 16:49:39',9,'Clarisol TinÃ©o','Factura por recepcion de inv no.25',2360.00,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(47,'2026-12-01','2026-12-01 17:04:37',385,'MAXIMILIANO ALMONTE RODRIGUEZ','Factura por recepcion de inv no.26',3115.20,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(48,'2026-12-02','2026-12-02 17:54:12',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.27',324.50,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(49,'2026-12-02','2026-12-02 17:56:04',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.28',194.70,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(50,'2026-12-03','2026-12-03 08:18:04',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.29',3894.00,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(51,'2026-12-03','2026-12-03 08:21:47',9,'Clarisol TinÃ©o','Factura por recepcion de inv no.30',1180.00,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(52,'2026-12-03','2026-12-03 14:31:06',8,'Samuel GrullÃ³n','Factura por recepcion de inv no.32',15576.00,NULL,NULL,0,3,NULL,NULL,0,1,'admin'),(53,'2026-12-04','2026-12-04 14:21:11',10,'TeÃ³filo Antonio RodrÃ­guez','pago a  proveedor | EFECTIVO | ANULADO: Prueba de anular',150.00,NULL,NULL,1,6,NULL,NULL,0,1,'admin');
/*!40000 ALTER TABLE `recibo_de_egreso` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `recibo_de_ingreso`
--

DROP TABLE IF EXISTS `recibo_de_ingreso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `recibo_de_ingreso` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `fecha` date DEFAULT NULL,
  `fecha_creacion` datetime DEFAULT NULL,
  `cliente` int DEFAULT NULL,
  `nombre_cliente` varchar(85) DEFAULT NULL,
  `concepto` text,
  `total_pagado` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_antes` decimal(12,2) DEFAULT NULL,
  `balance_pendiente_despues` decimal(12,2) DEFAULT NULL,
  `anulado` tinyint(1) NOT NULL DEFAULT '0',
  `caja_chica` int DEFAULT NULL,
  `numero` int DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `imprimir` tinyint(1) NOT NULL,
  `usuario` int DEFAULT NULL,
  `nombre_usuario` varchar(85) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_usuario9` (`usuario`) USING BTREE,
  KEY `FK8852E758B7EB70BC` (`cliente`) USING BTREE,
  KEY `FK8852E758A522BF30` (`usuario`) USING BTREE,
  KEY `fk_recibo_ing_secuencia_doc` (`secuencia_documento`),
  CONSTRAINT `fk_recibo_ing_secuencia_doc` FOREIGN KEY (`secuencia_documento`) REFERENCES `secuencia_documento` (`codigo`),
  CONSTRAINT `recibo_ingreso_ibfk_1` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`),
  CONSTRAINT `recibo_ingreso_ibfk_2` FOREIGN KEY (`cliente`) REFERENCES `cliente` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=63 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `recibo_de_ingreso`
--

LOCK TABLES `recibo_de_ingreso` WRITE;
/*!40000 ALTER TABLE `recibo_de_ingreso` DISABLE KEYS */;
INSERT INTO `recibo_de_ingreso` VALUES (1,'2026-11-17','2026-11-17 10:16:22',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #2',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(2,'2026-11-17','2026-11-17 10:22:35',13,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(3,'2026-11-17','2026-11-17 10:25:13',14,'MAXIMILIANO ALMONTE RODRIGUEZ','pago total',250.00,NULL,NULL,0,1,NULL,NULL,0,NULL,'Admin'),(4,'2026-11-17','2026-11-17 17:53:19',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #6',35.00,35.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(5,'2026-11-18','2026-11-18 15:12:34',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #7',35.00,35.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(6,'2026-11-18','2026-11-18 15:21:05',13,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(7,'2026-11-19','2026-11-19 14:39:50',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #9',320.00,320.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(8,'2026-11-19','2026-11-19 15:06:35',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #11',285.00,285.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(9,'2026-11-19','2026-11-19 16:58:13',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #21',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(10,'2026-11-19','2026-11-19 17:21:04',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #27',35.00,35.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(11,'2026-11-19','2026-11-19 17:47:36',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #29',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(12,'2026-11-20','2026-11-20 08:39:08',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #33',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(13,'2026-11-20','2026-11-20 08:39:43',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #34',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(14,'2026-11-20','2026-11-20 10:21:07',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #36',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(15,'2026-11-20','2026-11-20 11:02:01',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #41',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(16,'2026-11-20','2026-11-20 15:58:36',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #61',35.00,35.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(17,'2026-11-20','2026-11-20 16:45:19',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #66',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(18,'2026-11-23','2026-11-23 10:08:22',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #70',140.00,140.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(19,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(20,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(21,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(22,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(23,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(24,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(25,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(26,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(27,'2026-11-23','2026-11-23 10:27:24',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(28,'2026-11-23','2026-11-23 10:28:12',14,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(29,'2026-11-23','2026-11-23 13:27:50',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #74',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(30,'2026-11-23','2026-11-23 13:28:21',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #75',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(31,'2026-11-23','2026-11-23 13:40:14',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #76',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(32,'2026-11-23','2026-11-23 16:52:57',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #84',60.00,60.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(33,'2026-11-23','2026-11-23 17:36:36',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #86',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(34,'2026-11-23','2026-11-23 17:37:24',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #87',35.00,35.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(35,'2026-11-23','2026-11-23 17:43:54',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #88',15.00,15.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(36,'2026-11-24','2026-11-24 14:01:48',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #89',70.00,70.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(37,'2026-11-25','2026-11-25 12:44:19',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #93',280.00,280.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(38,'2026-11-26','2026-11-26 15:47:43',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #94',1000.00,1000.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(39,'2026-11-26','2026-11-26 15:49:07',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #95',300.00,300.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(40,'2026-12-01','2026-12-01 17:07:37',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #97',900.00,900.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(41,'2026-12-01','2026-12-01 17:10:20',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #98',1200.00,1200.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(42,'2026-12-01','2026-12-01 17:44:32',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #99',1200.00,1200.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(43,'2026-12-01','2026-12-01 17:45:57',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #100',375.00,375.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(44,'2026-12-03','2026-12-03 13:58:34',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #103',75.00,75.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(45,'2026-12-03','2026-12-03 14:38:25',13,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(46,'2026-12-03','2026-12-03 14:38:25',14,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(47,'2026-12-03','2026-12-03 14:38:25',13,NULL,'Pago con liquidacion de factura',140.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(48,'2026-12-03','2026-12-03 14:38:25',13,NULL,'Pago con liquidacion de factura',30.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(49,'2026-12-03','2026-12-03 14:38:25',13,NULL,'Pago con liquidacion de factura',150.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(50,'2026-12-03','2026-12-03 14:38:25',13,NULL,'Pago con liquidacion de factura',1800.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(51,'2026-12-03','2026-12-03 14:38:25',13,NULL,'Pago con liquidacion de factura',1200.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(52,'2026-12-03','2026-12-03 14:41:47',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(53,'2026-12-03','2026-12-03 14:41:47',13,NULL,'Pago con liquidacion de factura',35.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(54,'2026-12-03','2026-12-03 14:41:47',13,NULL,'Pago con liquidacion de factura',70.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(55,'2026-12-03','2026-12-03 14:41:47',14,NULL,'Pago con liquidacion de factura',105.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(56,'2026-12-03','2026-12-03 14:41:47',13,NULL,'Pago con liquidacion de factura',85.00,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL),(57,'2026-12-03','2026-12-03 16:25:14',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #107',75.00,75.00,0.00,0,NULL,NULL,NULL,0,1,'Administrador'),(58,'2026-12-03','2026-12-03 16:49:37',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #108',1125.00,1125.00,0.00,0,NULL,NULL,NULL,0,1,'admin'),(59,'2026-12-04','2026-12-04 08:51:04',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #114',70.00,70.00,0.00,0,NULL,NULL,NULL,0,2,'Cajero'),(60,'2026-12-04','2026-12-04 08:55:15',14,'MAXIMILIANO ALMONTE RODRIGUEZ','pago',105.00,NULL,NULL,0,5,NULL,NULL,0,2,'Cajero'),(61,'2026-12-04','2026-12-04 14:06:37',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #116',70.00,70.00,0.00,0,NULL,NULL,NULL,0,2,'Cajero'),(62,'2026-12-04','2026-12-04 14:50:10',13,'PUBLICO GENERAL','Recibo automÃ¡tica por Factura de venta #117',35.00,35.00,0.00,0,NULL,NULL,NULL,0,1,'admin');
/*!40000 ALTER TABLE `recibo_de_ingreso` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `salida_inventario`
--

DROP TABLE IF EXISTS `salida_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `salida_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `numero` int DEFAULT NULL,
  `secuencia_documento` int DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `solicitud_salida` int DEFAULT NULL,
  `fecha_registro` timestamp NULL DEFAULT NULL,
  `observacion` varchar(150) CHARACTER SET latin1 COLLATE latin1_swedish_ci DEFAULT NULL,
  `fecha_contabilizacion` timestamp NULL DEFAULT NULL,
  `tipo_documento` int DEFAULT NULL,
  `numero_documento` varchar(45) DEFAULT NULL,
  `moneda` int DEFAULT NULL,
  `solicitante` varchar(80) DEFAULT NULL,
  `anulada` tinyint(1) NOT NULL,
  `fecha_anulada` timestamp NULL DEFAULT NULL,
  `usuario` int DEFAULT NULL,
  `anulada_por` int DEFAULT NULL,
  `nombre_usuario` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_salida_inv` (`secuencia_documento`),
  KEY `salida_inventario_ibfk_1` (`usuario`),
  KEY `fk_salida_inv_tipo_doc_idx` (`tipo_documento`),
  CONSTRAINT `fk_salida_inv` FOREIGN KEY (`secuencia_documento`) REFERENCES `secuencia_documento` (`codigo`),
  CONSTRAINT `fk_salida_inv_tipo_doc` FOREIGN KEY (`tipo_documento`) REFERENCES `tipo_documento` (`codigo`),
  CONSTRAINT `fk_salida_inv_usaurio` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`),
  CONSTRAINT `salida_inventario_ibfk_1` FOREIGN KEY (`usuario`) REFERENCES `usuario` (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=184 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `salida_inventario`
--

LOCK TABLES `salida_inventario` WRITE;
/*!40000 ALTER TABLE `salida_inventario` DISABLE KEYS */;
INSERT INTO `salida_inventario` VALUES (1,NULL,NULL,'2026-11-17',NULL,'2026-11-17 14:10:41','Salida por Traslado de Inventario #1. ',NULL,2,'1',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(2,NULL,NULL,'2026-11-17',NULL,'2026-11-17 14:11:15','Salida automÃ¡tica por Factura POS #1','2026-11-17 14:11:15',5,'1',NULL,NULL,0,NULL,1,NULL,'Administrador'),(3,NULL,NULL,'2026-11-17',NULL,'2026-11-17 14:15:55','Salida por Traslado de Inventario #2. ',NULL,2,'2',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(4,NULL,NULL,'2026-11-17',NULL,'2026-11-17 14:16:22','Salida automÃ¡tica por Factura POS #2','2026-11-17 14:16:22',5,'2',NULL,NULL,0,NULL,1,NULL,'Administrador'),(5,NULL,NULL,'2026-11-17',NULL,'2026-11-17 14:19:10','Salida por Traslado de Inventario #3. cafe',NULL,2,'3',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(6,NULL,NULL,'2026-11-17',NULL,'2026-11-17 14:19:44','Salida automÃ¡tica por Factura POS #3','2026-11-17 14:19:44',5,'3',NULL,NULL,0,NULL,1,NULL,'Administrador'),(7,NULL,NULL,'2026-11-17',NULL,'2026-11-17 15:43:07','Salida automÃ¡tica por Factura POS #4','2026-11-17 15:43:07',5,'4',NULL,NULL,0,NULL,1,NULL,'Administrador'),(14,NULL,NULL,'2026-11-17',NULL,'2026-11-17 18:32:12','Salida automÃ¡tica por Factura POS #5','2026-11-17 18:32:11',5,'5',NULL,NULL,0,NULL,1,NULL,'Administrador'),(15,NULL,NULL,'2026-11-17',NULL,'2026-11-17 21:53:19','Salida automÃ¡tica por Factura POS #6','2026-11-17 21:53:19',5,'6',NULL,NULL,0,NULL,1,NULL,'Administrador'),(22,NULL,NULL,'2026-11-18',NULL,'2026-11-18 19:12:34','Salida automÃ¡tica por Factura POS #7','2026-11-18 19:12:34',5,'7',NULL,NULL,0,NULL,1,NULL,'Administrador'),(23,NULL,NULL,'2026-11-18',NULL,'2026-11-18 19:19:40','Salida automÃ¡tica por Factura POS #8','2026-11-18 19:19:40',5,'8',NULL,NULL,0,NULL,1,NULL,'Administrador'),(36,NULL,NULL,'2026-11-19',NULL,'2026-11-19 18:39:50','Salida automÃ¡tica por Factura POS #9','2026-11-19 18:39:50',5,'9',NULL,NULL,0,NULL,1,NULL,'Administrador'),(37,NULL,NULL,'2026-11-19',NULL,'2026-11-19 18:40:39','Salida automÃ¡tica por Factura POS #10','2026-11-19 18:40:39',5,'10',NULL,NULL,0,NULL,1,NULL,'Administrador'),(38,NULL,NULL,'2026-11-19',NULL,'2026-11-19 19:06:35','Salida automÃ¡tica por Factura POS #11','2026-11-19 19:06:35',5,'11',NULL,NULL,0,NULL,1,NULL,'Administrador'),(72,NULL,NULL,'2026-11-19',NULL,'2026-11-19 20:58:13','Salida automÃ¡tica por Factura POS #21','2026-11-19 20:58:13',5,'21',NULL,NULL,0,NULL,1,NULL,'Administrador'),(73,NULL,NULL,'2026-11-19',NULL,'2026-11-19 21:05:30','Salida automÃ¡tica por Factura POS #22','2026-11-19 21:05:30',5,'22',NULL,NULL,0,NULL,1,NULL,'Administrador'),(78,NULL,NULL,'2026-11-19',NULL,'2026-11-19 21:21:04','Salida automÃ¡tica por Factura POS #27','2026-11-19 21:21:04',5,'27',NULL,NULL,0,NULL,1,NULL,'Administrador'),(79,NULL,NULL,'2026-11-19',NULL,'2026-11-19 21:25:48','Salida automÃ¡tica por Factura POS #28','2026-11-19 21:25:48',5,'28',NULL,NULL,0,NULL,1,NULL,'Administrador'),(80,NULL,NULL,'2026-11-19',NULL,'2026-11-19 21:47:36','Salida automÃ¡tica por Factura POS #29','2026-11-19 21:47:36',5,'29',NULL,NULL,0,NULL,1,NULL,'Administrador'),(83,NULL,NULL,'2026-11-20',NULL,'2026-11-20 12:17:36','Salida por Traslado de Inventario #4. ',NULL,2,'4',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(84,NULL,NULL,'2026-11-20',NULL,'2026-11-20 12:18:52','Salida automÃ¡tica por Factura POS #32','2026-11-20 12:18:52',5,'32',NULL,NULL,0,NULL,1,NULL,'Administrador'),(85,NULL,NULL,'2026-11-20',NULL,'2026-11-20 12:39:08','Salida automÃ¡tica por Factura POS #33','2026-11-20 12:39:08',5,'33',NULL,NULL,0,NULL,1,NULL,'Administrador'),(86,NULL,NULL,'2026-11-20',NULL,'2026-11-20 12:39:43','Salida automÃ¡tica por Factura POS #34','2026-11-20 12:39:43',5,'34',NULL,NULL,0,NULL,1,NULL,'Administrador'),(87,NULL,NULL,'2026-11-20',NULL,'2026-11-20 12:47:52','Salida automÃ¡tica por Factura POS #35','2026-11-20 12:47:52',5,'35',NULL,NULL,0,NULL,1,NULL,'Administrador'),(88,NULL,NULL,'2026-11-20',NULL,'2026-11-20 14:21:07','Salida automÃ¡tica por Factura POS #36','2026-11-20 14:21:07',5,'36',NULL,NULL,0,NULL,1,NULL,'Administrador'),(90,NULL,NULL,'2026-11-20',NULL,'2026-11-20 14:35:54','Salida automÃ¡tica por Factura POS #38','2026-11-20 14:35:53',5,'38',NULL,NULL,0,NULL,1,NULL,'Administrador'),(91,NULL,NULL,'2026-11-20',NULL,'2026-11-20 14:36:22','Salida automÃ¡tica por Factura POS #39','2026-11-20 14:36:22',5,'39',NULL,NULL,0,NULL,1,NULL,'Administrador'),(92,NULL,NULL,'2026-11-20',NULL,'2026-11-20 14:53:10','Salida automÃ¡tica por Factura POS #40','2026-11-20 14:53:10',5,'40',NULL,NULL,0,NULL,1,NULL,'Administrador'),(93,NULL,NULL,'2026-11-20',NULL,'2026-11-20 15:02:01','Salida automÃ¡tica por Factura POS #41','2026-11-20 15:02:01',5,'41',NULL,NULL,0,NULL,1,NULL,'Administrador'),(94,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:03:33','Salida automÃ¡tica por Factura POS #42','2026-11-20 18:03:33',5,'42',NULL,NULL,0,NULL,1,NULL,'Administrador'),(96,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:16:04','Salida automÃ¡tica por Factura POS #44','2026-11-20 18:16:04',5,'44',NULL,NULL,0,NULL,1,NULL,'Administrador'),(99,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:23:24','Salida automÃ¡tica por Factura POS #47','2026-11-20 18:23:24',5,'47',NULL,NULL,0,NULL,1,NULL,'Administrador'),(100,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:24:34','Salida automÃ¡tica por Factura POS #48','2026-11-20 18:24:34',5,'48',NULL,NULL,0,NULL,1,NULL,'Administrador'),(101,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:28:49','Salida automÃ¡tica por Factura POS #49','2026-11-20 18:28:49',5,'49',NULL,NULL,0,NULL,1,NULL,'Administrador'),(102,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:29:44','Salida automÃ¡tica por Factura POS #50','2026-11-20 18:29:44',5,'50',NULL,NULL,0,NULL,1,NULL,'Administrador'),(103,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:55:22','Salida automÃ¡tica por Factura POS #51','2026-11-20 18:55:22',5,'51',NULL,NULL,0,NULL,1,NULL,'Administrador'),(104,NULL,NULL,'2026-11-20',NULL,'2026-11-20 18:56:47','Salida automÃ¡tica por Factura POS #52','2026-11-20 18:56:47',5,'52',NULL,NULL,0,NULL,1,NULL,'Administrador'),(105,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:44:22','Salida automÃ¡tica por Factura POS #53','2026-11-20 19:44:22',5,'53',NULL,NULL,0,NULL,1,NULL,'Administrador'),(106,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:45:10','Salida automÃ¡tica por Factura POS #54','2026-11-20 19:45:10',5,'54',NULL,NULL,0,NULL,1,NULL,'Administrador'),(107,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:45:31','Salida automÃ¡tica por Factura POS #55','2026-11-20 19:45:31',5,'55',NULL,NULL,0,NULL,1,NULL,'Administrador'),(108,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:45:55','Salida automÃ¡tica por Factura POS #56','2026-11-20 19:45:55',5,'56',NULL,NULL,0,NULL,1,NULL,'Administrador'),(109,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:47:00','Salida automÃ¡tica por Factura POS #57','2026-11-20 19:47:00',5,'57',NULL,NULL,0,NULL,1,NULL,'Administrador'),(110,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:54:46','Salida automÃ¡tica por Factura POS #58','2026-11-20 19:54:46',5,'58',NULL,NULL,0,NULL,1,NULL,'Administrador'),(111,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:55:18','Salida automÃ¡tica por Factura POS #59','2026-11-20 19:55:18',5,'59',NULL,NULL,0,NULL,1,NULL,'Administrador'),(112,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:56:08','Salida automÃ¡tica por Factura POS #60','2026-11-20 19:56:08',5,'60',NULL,NULL,0,NULL,1,NULL,'Administrador'),(113,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:58:36','Salida automÃ¡tica por Factura POS #61','2026-11-20 19:58:36',5,'61',NULL,NULL,0,NULL,1,NULL,'Administrador'),(114,NULL,NULL,'2026-11-20',NULL,'2026-11-20 19:59:27','Salida automÃ¡tica por Factura POS #62','2026-11-20 19:59:27',5,'62',NULL,NULL,0,NULL,1,NULL,'Administrador'),(115,NULL,NULL,'2026-11-20',NULL,'2026-11-20 20:08:25','Salida automÃ¡tica por Factura POS #63','2026-11-20 20:08:25',5,'63',NULL,NULL,0,NULL,1,NULL,'Administrador'),(118,NULL,NULL,'2026-11-20',NULL,'2026-11-20 20:45:19','Salida automÃ¡tica por Factura POS #66','2026-11-20 20:45:19',5,'66',NULL,NULL,0,NULL,1,NULL,'Administrador'),(119,NULL,NULL,'2026-11-20',NULL,'2026-11-20 20:50:21','Salida automÃ¡tica por Factura POS #67','2026-11-20 20:50:21',5,'67',NULL,NULL,0,NULL,1,NULL,'Administrador'),(122,NULL,NULL,'2026-11-23',NULL,'2026-11-23 14:08:22','Salida automÃ¡tica por Factura POS #70','2026-11-23 14:08:22',5,'70',NULL,NULL,0,NULL,1,NULL,'Administrador'),(123,NULL,NULL,'2026-11-23',NULL,'2026-11-23 14:25:51','Salida automÃ¡tica por Factura POS #71','2026-11-23 14:25:51',5,'71',NULL,NULL,0,NULL,1,NULL,'Administrador'),(124,NULL,NULL,'2026-11-23',NULL,'2026-11-23 15:36:17','Salida automÃ¡tica por Factura POS #72','2026-11-23 15:36:17',5,'72',NULL,NULL,0,NULL,1,NULL,'Administrador'),(125,NULL,NULL,'2026-11-23',NULL,'2026-11-23 17:17:24','Salida automÃ¡tica por Factura POS #73','2026-11-23 17:17:24',5,'73',NULL,NULL,0,NULL,1,NULL,'Administrador'),(126,NULL,NULL,'2026-11-23',NULL,'2026-11-23 17:27:50','Salida automÃ¡tica por Factura POS #74','2026-11-23 17:27:50',5,'74',NULL,NULL,0,NULL,1,NULL,'Administrador'),(127,NULL,NULL,'2026-11-23',NULL,'2026-11-23 17:28:21','Salida automÃ¡tica por Factura POS #75','2026-11-23 17:28:21',5,'75',NULL,NULL,0,NULL,1,NULL,'Administrador'),(128,NULL,NULL,'2026-11-23',NULL,'2026-11-23 17:40:14','Salida automÃ¡tica por Factura POS #76','2026-11-23 17:40:14',5,'76',NULL,NULL,0,NULL,1,NULL,'Administrador'),(129,NULL,NULL,'2026-11-23',NULL,'2026-11-23 17:40:49','Salida automÃ¡tica por Factura POS #77','2026-11-23 17:40:49',5,'77',NULL,NULL,0,NULL,1,NULL,'Administrador'),(131,NULL,NULL,'2026-11-23',NULL,'2026-11-23 18:54:12','Salida por Traslado de Inventario #5. ',NULL,2,'5',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(132,NULL,NULL,'2026-11-23',NULL,'2026-11-23 18:54:46','Salida por Traslado de Inventario #6. ',NULL,2,'6',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(133,NULL,NULL,'2026-11-23',NULL,'2026-11-23 18:55:23','Salida automÃ¡tica por Factura POS #79','2026-11-23 18:55:23',5,'79',NULL,NULL,0,NULL,1,NULL,'Administrador'),(134,NULL,NULL,'2026-11-23',NULL,'2026-11-23 20:36:24','Salida automÃ¡tica por Factura POS #80','2026-11-23 20:36:24',5,'80',NULL,NULL,0,NULL,1,NULL,'Administrador'),(138,NULL,NULL,'2026-11-23',NULL,'2026-11-23 20:51:34','Salida por Traslado de Inventario #7. ',NULL,2,'7',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(139,NULL,NULL,'2026-11-23',NULL,'2026-11-23 20:52:57','Salida automÃ¡tica por Factura POS #84','2026-11-23 20:52:57',5,'84',NULL,NULL,0,NULL,1,NULL,'Administrador'),(140,NULL,NULL,'2026-11-23',NULL,'2026-11-23 21:04:57','Salida automÃ¡tica por Factura POS #85','2026-11-23 21:04:57',5,'85',NULL,NULL,0,NULL,1,NULL,'Administrador'),(141,NULL,NULL,'2026-11-23',NULL,'2026-11-23 21:36:36','Salida automÃ¡tica por Factura POS #86','2026-11-23 21:36:36',5,'86',NULL,NULL,0,NULL,1,NULL,'Administrador'),(142,NULL,NULL,'2026-11-23',NULL,'2026-11-23 21:37:24','Salida automÃ¡tica por Factura POS #87','2026-11-23 21:37:24',5,'87',NULL,NULL,0,NULL,1,NULL,'Administrador'),(143,NULL,NULL,'2026-11-23',NULL,'2026-11-23 21:43:54','Salida automÃ¡tica por Factura POS #88','2026-11-23 21:43:54',5,'88',NULL,NULL,0,NULL,1,NULL,'Administrador'),(144,NULL,NULL,'2026-11-24',NULL,'2026-11-24 18:01:48','Salida automÃ¡tica por Factura POS #89','2026-11-24 18:01:48',5,'89',NULL,NULL,0,NULL,1,NULL,'Administrador'),(145,NULL,NULL,'2026-11-24',NULL,'2026-11-24 18:02:33','Salida automÃ¡tica por Factura POS #90','2026-11-24 18:02:33',5,'90',NULL,NULL,0,NULL,1,NULL,'Administrador'),(146,NULL,NULL,'2026-11-24',NULL,'2026-11-24 18:04:54','Salida automÃ¡tica por Factura POS #91','2026-11-24 18:04:54',5,'91',NULL,NULL,0,NULL,1,NULL,'Administrador'),(147,NULL,NULL,'2026-11-24',NULL,'2026-11-24 18:05:21','Salida automÃ¡tica por Factura POS #92','2026-11-24 18:05:21',5,'92',NULL,NULL,0,NULL,1,NULL,'Administrador'),(148,NULL,NULL,'2026-11-25',NULL,'2026-11-25 15:40:55','Salida por Ajuste de Inventario #21. Conteo cÃ­clico #1 (faltante)',NULL,3,'21',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(149,NULL,NULL,'2026-11-25',NULL,'2026-11-25 16:44:19','Salida automÃ¡tica por Factura POS #93','2026-11-25 16:44:19',5,'93',NULL,NULL,0,NULL,1,NULL,'Administrador'),(150,NULL,NULL,'2026-11-25',NULL,'2026-11-25 21:24:05','Salida por Traslado de Inventario #8. ',NULL,2,'8',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(151,NULL,NULL,'2026-11-26',NULL,'2026-11-26 18:16:28','Salida por Traslado de Inventario #9. ReposiciÃ³n del mostrador',NULL,2,'9',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(152,NULL,NULL,'2026-11-26',NULL,'2026-11-26 19:47:43','Salida automÃ¡tica por Factura POS #94','2026-11-26 19:47:43',5,'94',NULL,NULL,0,NULL,1,NULL,'Administrador'),(153,NULL,NULL,'2026-11-26',NULL,'2026-11-26 19:49:07','Salida automÃ¡tica por Factura POS #95','2026-11-26 19:49:07',5,'95',NULL,NULL,0,NULL,1,NULL,'Administrador'),(154,NULL,NULL,'2026-11-26',NULL,'2026-11-26 21:37:51','Salida por Merma de Inventario #1. ',NULL,2,'1',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(155,NULL,NULL,'2026-11-26',NULL,'2026-11-26 21:39:54','Salida por Merma de Inventario #2. ',NULL,2,'2',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(156,NULL,NULL,'2026-11-27',NULL,'2026-11-27 19:10:40','Salida por Merma de Inventario #3. ',NULL,2,'3',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(157,NULL,NULL,'2026-11-27',NULL,'2026-11-27 19:49:04','Salida por Traslado de Inventario #10. ',NULL,2,'10',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(158,NULL,NULL,'2026-11-27',NULL,'2026-11-27 19:51:28','Salida por Ajuste de Inventario #22. reducion',NULL,3,'22',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(159,NULL,NULL,'2026-11-27',NULL,'2026-11-27 19:53:18','Salida por Ajuste de Inventario #23. aumento',NULL,3,'23',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(161,NULL,NULL,'2026-12-01',NULL,'2026-12-01 21:05:01','Salida por Traslado de Inventario #11. ',NULL,2,'11',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(162,NULL,NULL,'2026-12-01',NULL,'2026-12-01 21:07:37','Salida automÃ¡tica por Factura POS #97','2026-12-01 21:07:37',5,'97',NULL,NULL,0,NULL,1,NULL,'Administrador'),(163,NULL,NULL,'2026-12-01',NULL,'2026-12-01 21:10:20','Salida automÃ¡tica por Factura POS #98','2026-12-01 21:10:20',5,'98',NULL,NULL,0,NULL,1,NULL,'Administrador'),(164,NULL,NULL,'2026-12-01',NULL,'2026-12-01 21:44:31','Salida automÃ¡tica por Factura POS #99','2026-12-01 21:44:31',5,'99',NULL,NULL,0,NULL,1,NULL,'Administrador'),(165,NULL,NULL,'2026-12-01',NULL,'2026-12-01 21:45:57','Salida automÃ¡tica por Factura POS #100','2026-12-01 21:45:57',5,'100',NULL,NULL,0,NULL,1,NULL,'Administrador'),(166,NULL,NULL,'2026-12-03',NULL,'2026-12-03 15:28:48','Salida por Traslado de Inventario #12. rwere',NULL,2,'12',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(167,NULL,NULL,'2026-12-03',NULL,'2026-12-03 15:30:24','Salida automÃ¡tica por Factura POS #101','2026-12-03 15:30:24',5,'101',NULL,NULL,0,NULL,1,NULL,'Administrador'),(168,NULL,NULL,'2026-12-03',NULL,'2026-12-03 15:32:44','Salida por Traslado de Inventario #13. ',NULL,2,'13',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(169,NULL,NULL,'2026-12-03',NULL,'2026-12-03 15:35:42','Salida automÃ¡tica por Factura POS #102','2026-12-03 15:35:42',5,'102',NULL,NULL,0,NULL,1,NULL,'Administrador'),(170,NULL,NULL,'2026-12-03',NULL,'2026-12-03 17:58:34','Salida automÃ¡tica por Factura POS #103','2026-12-03 17:58:34',5,'103',NULL,NULL,0,NULL,1,NULL,'Administrador'),(171,NULL,NULL,'2026-12-03',NULL,'2026-12-03 18:31:32','Salida por Traslado de Inventario #14. ',NULL,2,'14',NULL,NULL,0,NULL,1,NULL,'SISTEMA'),(172,NULL,NULL,'2026-12-03',NULL,'2026-12-03 18:33:41','Salida automÃ¡tica por Factura POS #104','2026-12-03 18:33:41',5,'104',NULL,NULL,0,NULL,1,NULL,'Administrador'),(173,NULL,NULL,'2026-12-03',NULL,'2026-12-03 18:35:07','Salida automÃ¡tica por Factura POS #105','2026-12-03 18:35:07',5,'105',NULL,NULL,0,NULL,1,NULL,'Administrador'),(174,NULL,NULL,'2026-12-03',NULL,'2026-12-03 18:40:57','Salida automÃ¡tica por Factura POS #106','2026-12-03 18:40:57',5,'106',NULL,NULL,0,NULL,1,NULL,'Administrador'),(175,NULL,NULL,'2026-12-03',NULL,'2026-12-03 20:25:14','Salida automÃ¡tica por Factura POS #107','2026-12-03 20:25:14',5,'107',NULL,NULL,0,NULL,1,NULL,'Administrador'),(176,NULL,NULL,'2026-12-03',NULL,'2026-12-03 20:49:37','Salida automÃ¡tica por Factura POS #108','2026-12-03 20:49:37',5,'108',NULL,NULL,0,NULL,1,NULL,'admin'),(177,NULL,NULL,'2026-12-03',NULL,'2026-12-03 20:51:33','Salida automÃ¡tica por Factura POS #109','2026-12-03 20:51:33',5,'109',NULL,NULL,0,NULL,1,NULL,'admin'),(178,NULL,NULL,'2026-12-04',NULL,'2026-12-04 12:51:04','Salida automÃ¡tica por Factura POS #114','2026-12-04 12:51:04',5,'114',NULL,NULL,0,NULL,2,NULL,'Cajero'),(179,NULL,NULL,'2026-12-04',NULL,'2026-12-04 12:53:23','Salida automÃ¡tica por Factura POS #115','2026-12-04 12:53:23',5,'115',NULL,NULL,0,NULL,2,NULL,'Cajero'),(180,NULL,NULL,'2026-12-04',NULL,'2026-12-04 12:59:52','salida',NULL,NULL,NULL,NULL,NULL,0,NULL,NULL,NULL,NULL),(181,NULL,NULL,'2026-12-04',NULL,'2026-12-04 18:06:37','Salida automÃ¡tica por Factura POS #116','2026-12-04 18:06:37',5,'116',NULL,NULL,0,NULL,2,NULL,'Cajero'),(182,NULL,NULL,'2026-12-04',NULL,'2026-12-04 18:50:09','Salida automÃ¡tica por Factura POS #117','2026-12-04 18:50:09',5,'117',NULL,NULL,0,NULL,1,NULL,'admin'),(183,NULL,NULL,'2026-12-04',NULL,'2026-12-04 20:28:13','Salida automÃ¡tica por Factura POS #118','2026-12-04 20:28:13',5,'118',NULL,NULL,0,NULL,1,NULL,'admin');
/*!40000 ALTER TABLE `salida_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `secuencia_documento`
--

DROP TABLE IF EXISTS `secuencia_documento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `secuencia_documento` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `tipo_documento` int NOT NULL,
  `numero` int NOT NULL,
  `prefijo` varchar(4) DEFAULT NULL,
  `usuario` int NOT NULL,
  `sufijo` varchar(10) DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `fecha_actualizacion` datetime DEFAULT CURRENT_TIMESTAMP,
  `creado_por` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_secuencia_doc_tipo_documento` (`tipo_documento`),
  CONSTRAINT `fk_sec_documento_tipo_doc` FOREIGN KEY (`tipo_documento`) REFERENCES `tipo_documento` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `secuencia_documento`
--

LOCK TABLES `secuencia_documento` WRITE;
/*!40000 ALTER TABLE `secuencia_documento` DISABLE KEYS */;
/*!40000 ALTER TABLE `secuencia_documento` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sub_categoria`
--

DROP TABLE IF EXISTS `sub_categoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sub_categoria` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `categoria` int NOT NULL,
  `nombre` varchar(45) NOT NULL,
  `fecha_creacion` timestamp NOT NULL,
  `creada_por` varchar(50) NOT NULL,
  `habilitada` bit(1) NOT NULL,
  PRIMARY KEY (`codigo`),
  KEY `fk_sub_categoria_categoria` (`categoria`) USING BTREE,
  CONSTRAINT `sub_categoria_ibfk_1` FOREIGN KEY (`categoria`) REFERENCES `categoria` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sub_categoria`
--

LOCK TABLES `sub_categoria` WRITE;
/*!40000 ALTER TABLE `sub_categoria` DISABLE KEYS */;
/*!40000 ALTER TABLE `sub_categoria` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_ajuste`
--

DROP TABLE IF EXISTS `tipo_ajuste`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_ajuste` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_ajuste`
--

LOCK TABLES `tipo_ajuste` WRITE;
/*!40000 ALTER TABLE `tipo_ajuste` DISABLE KEYS */;
INSERT INTO `tipo_ajuste` VALUES (1,'INCREMENTO'),(2,'DISMINUCION');
/*!40000 ALTER TABLE `tipo_ajuste` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_compra`
--

DROP TABLE IF EXISTS `tipo_compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_compra` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_compra`
--

LOCK TABLES `tipo_compra` WRITE;
/*!40000 ALTER TABLE `tipo_compra` DISABLE KEYS */;
INSERT INTO `tipo_compra` VALUES (1,'FORMAL'),(2,'INFORMAL');
/*!40000 ALTER TABLE `tipo_compra` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_documento`
--

DROP TABLE IF EXISTS `tipo_documento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_documento` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(45) NOT NULL,
  `modulo` int DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `creado_por` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_documento`
--

LOCK TABLES `tipo_documento` WRITE;
/*!40000 ALTER TABLE `tipo_documento` DISABLE KEYS */;
INSERT INTO `tipo_documento` VALUES (1,'ENTRADA DE INVENTARIO',1,'2026-09-16 04:00:00','ADMIN'),(2,'SALIDA DE INVENTARIO',1,'2026-09-16 04:00:00','ADMIN'),(3,'AJUSTE DE INVENTARIO',1,'2026-09-16 04:00:00','ADMIN'),(4,'TRANSFERENCIA DE INVENTARIO',1,'2026-09-18 04:00:00','ADMIN'),(5,'FACTURA DE VENTA',1,'2026-09-18 04:00:00','ADMIN'),(6,'ANULACION  DE  FACTURA',1,'2026-09-22 19:13:09','ADMIN'),(7,'DEVOLUCION DE VENTA',1,'2026-09-22 04:00:00','ADMIN'),(8,'ORDEN COMPRA',1,'2026-09-29 04:00:00','ADMIN'),(9,'RECEPCION DE MERCANCIA',1,'2026-10-02 04:00:00','ADMIN'),(10,'DEVOLUCION A PROVEEDOR',1,'2026-11-12 21:50:43','ADMIN');
/*!40000 ALTER TABLE `tipo_documento` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_merma`
--

DROP TABLE IF EXISTS `tipo_merma`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_merma` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(100) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_tipo_merma_descripcion` (`descripcion`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_merma`
--

LOCK TABLES `tipo_merma` WRITE;
/*!40000 ALTER TABLE `tipo_merma` DISABLE KEYS */;
INSERT INTO `tipo_merma` VALUES (1,'VENCIMIENTO',1),(2,'DAÃ‘O / ROTURA',1),(3,'ROBO / PÃ‰RDIDA',1),(4,'CONSUMO INTERNO',1),(5,'OTRO',1);
/*!40000 ALTER TABLE `tipo_merma` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_movimiento`
--

DROP TABLE IF EXISTS `tipo_movimiento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_movimiento` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(45) NOT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `creado_por` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=latin1;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_movimiento`
--

LOCK TABLES `tipo_movimiento` WRITE;
/*!40000 ALTER TABLE `tipo_movimiento` DISABLE KEYS */;
INSERT INTO `tipo_movimiento` VALUES (1,'ENTRADA','2026-09-15 04:00:00','ADMIN'),(2,'SALIDA','2026-09-15 04:00:00','ADMIN'),(3,'AJUSTE','2026-09-15 04:00:00','ADMIN');
/*!40000 ALTER TABLE `tipo_movimiento` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_suplidor`
--

DROP TABLE IF EXISTS `tipo_suplidor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_suplidor` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(20) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_suplidor`
--

LOCK TABLES `tipo_suplidor` WRITE;
/*!40000 ALTER TABLE `tipo_suplidor` DISABLE KEYS */;
INSERT INTO `tipo_suplidor` VALUES (1,'Formal'),(2,'Informal');
/*!40000 ALTER TABLE `tipo_suplidor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tipo_venta`
--

DROP TABLE IF EXISTS `tipo_venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tipo_venta` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(10) DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tipo_venta`
--

LOCK TABLES `tipo_venta` WRITE;
/*!40000 ALTER TABLE `tipo_venta` DISABLE KEYS */;
INSERT INTO `tipo_venta` VALUES (1,'CONTADO'),(2,'CREDITO');
/*!40000 ALTER TABLE `tipo_venta` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `traslado_inventario`
--

DROP TABLE IF EXISTS `traslado_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `traslado_inventario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `numero_documento` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_emision` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_recepcion` datetime DEFAULT NULL,
  `almacen_origen` int NOT NULL,
  `almacen_destino` int NOT NULL,
  `usuario_envia` int NOT NULL,
  `usuario_recibe` int DEFAULT NULL,
  `estado` int NOT NULL,
  `observacion` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_numero_documento_traslado` (`numero_documento`),
  KEY `fk_traslado_almacen_destino` (`almacen_destino`),
  KEY `fk_traslado_almacen_origen` (`almacen_origen`),
  KEY `fk_traslado_usuario_envia` (`usuario_envia`),
  KEY `fk_traslado_usuario_recibe` (`usuario_recibe`),
  KEY `fk_traslado_almacen_estado_idx` (`estado`),
  CONSTRAINT `fk_traslado_almacen_destino` FOREIGN KEY (`almacen_destino`) REFERENCES `almacen` (`codigo`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_traslado_almacen_estado` FOREIGN KEY (`estado`) REFERENCES `estado_documento` (`codigo`),
  CONSTRAINT `fk_traslado_almacen_origen` FOREIGN KEY (`almacen_origen`) REFERENCES `almacen` (`codigo`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_traslado_usuario_envia` FOREIGN KEY (`usuario_envia`) REFERENCES `usuario` (`codigo`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_traslado_usuario_recibe` FOREIGN KEY (`usuario_recibe`) REFERENCES `usuario` (`codigo`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `traslado_inventario`
--

LOCK TABLES `traslado_inventario` WRITE;
/*!40000 ALTER TABLE `traslado_inventario` DISABLE KEYS */;
INSERT INTO `traslado_inventario` VALUES (1,'TR-1794924641224','2026-11-17 10:10:41',NULL,1,2,1,NULL,3,''),(2,'TR-1794924955189','2026-11-17 10:15:55',NULL,1,2,1,NULL,3,''),(3,'TR-1794925150415','2026-11-17 10:19:10',NULL,1,2,1,NULL,3,'cafe'),(4,'TR-1795177055598','2026-11-20 08:17:36',NULL,1,2,1,NULL,3,''),(5,'TR-1795460052066','2026-11-23 14:54:12',NULL,1,2,1,NULL,3,''),(6,'TR-1795460085491','2026-11-23 14:54:46',NULL,1,2,1,NULL,3,''),(7,'TR-1795467093864','2026-11-23 16:51:34',NULL,1,2,1,NULL,3,''),(8,'TR-1795641845168','2026-11-25 17:24:05',NULL,1,2,1,NULL,3,''),(9,'TR-1795716988334','2026-11-26 14:16:28',NULL,1,2,1,NULL,3,'ReposiciÃ³n del mostrador'),(10,'TR-1795808943463','2026-11-27 15:49:03',NULL,1,2,1,NULL,3,''),(11,'TR-1796159100814','2026-12-01 17:05:01',NULL,1,2,1,NULL,3,''),(12,'TR-1796311727996','2026-12-03 11:28:48',NULL,1,2,1,NULL,3,'rwere'),(13,'TR-1796311963501','2026-12-03 11:32:44',NULL,1,2,1,NULL,3,''),(14,'TR-1796322692376','2026-12-03 14:31:32',NULL,1,2,1,NULL,3,'');
/*!40000 ALTER TABLE `traslado_inventario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `unidad`
--

DROP TABLE IF EXISTS `unidad`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `unidad` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(50) DEFAULT NULL,
  `abreviatura` varchar(6) DEFAULT NULL,
  `creada_por` varchar(50) DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `habilitada` bit(1) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `unidad`
--

LOCK TABLES `unidad` WRITE;
/*!40000 ALTER TABLE `unidad` DISABLE KEYS */;
INSERT INTO `unidad` VALUES (1,'UNIDAD','UD','ADMIN','2025-09-26 18:30:00',_binary ''),(2,'PAQUETE','PQ','ADMIN','2026-10-05 13:05:51',_binary ''),(3,'CAJA','CJ','ADMIN','2026-10-05 13:05:51',_binary ''),(4,'LIBRA','LB','ADMIN','2026-10-05 13:07:18',_binary ''),(5,'SACO','SC','ADMIN','2026-10-05 13:07:18',_binary ''),(6,'SOBRE','SB','ADMIN','2026-10-05 13:13:48',_binary ''),(7,'FALDO','FD','ADMIN','2026-10-05 13:13:48',_binary ''),(8,'CAJITA','CJ','ADMIN','2026-10-05 13:13:48',_binary '');
/*!40000 ALTER TABLE `unidad` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `unidad_de_venta`
--

DROP TABLE IF EXISTS `unidad_de_venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `unidad_de_venta` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(15) NOT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `unidad_de_venta`
--

LOCK TABLES `unidad_de_venta` WRITE;
/*!40000 ALTER TABLE `unidad_de_venta` DISABLE KEYS */;
INSERT INTO `unidad_de_venta` VALUES (1,'UNIDAD'),(2,'LIBRA'),(3,'PAQUETE');
/*!40000 ALTER TABLE `unidad_de_venta` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuario`
--

DROP TABLE IF EXISTS `usuario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuario` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) DEFAULT NULL,
  `rol` varchar(20) NOT NULL DEFAULT 'CAJERO',
  `usuario` varchar(25) DEFAULT NULL,
  `contrasena` varchar(80) DEFAULT NULL,
  `debe_cambiar_clave` bit(1) NOT NULL DEFAULT b'0',
  `intentos_fallidos` int NOT NULL DEFAULT '0',
  `bloqueado_hasta` datetime DEFAULT NULL,
  `fecha_creacion` timestamp NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `creado_por` varchar(50) DEFAULT NULL,
  `habilitado` bit(1) NOT NULL DEFAULT b'1',
  `fecha_actualizacion` datetime DEFAULT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `uk_usuario_usuario` (`usuario`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=latin1 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuario`
--

LOCK TABLES `usuario` WRITE;
/*!40000 ALTER TABLE `usuario` DISABLE KEYS */;
INSERT INTO `usuario` VALUES (1,'admin','ADMINISTRADOR','admin','$2a$10$xO99hzRYVxhB2weX.akgpOA7vHA3ZL53F6CCG6iXH085es67fN7Ia',_binary '\0',0,NULL,'2026-12-03 21:28:12','admin',_binary '','2026-12-03 16:24:48'),(2,'Cajero','CAJERO','prueba1','$2a$10$G0BGhEzK6LG4nsCxjVyw.eHv25kFfAmHYw3NQBzZ07u7VMf4aB58m',_binary '\0',0,NULL,'2026-12-03 21:31:45','admin',_binary '','2026-12-04 08:17:57'),(3,'NINO ALMONTE','SUPERVISOR','nino','$2a$10$nDhAoUiSeFVh3fZlZjpJUe.4Jqj6mM3GattJicBmFuRFl3tNkTrgm',_binary '\0',0,'2026-12-04 10:04:52','2026-12-04 12:28:44','admin',_binary '','2026-12-04 08:29:11'),(4,'auditor','AUDITOR','auditor','$2a$10$zUOsp.kNgK72Bqaw99.HaOf/4bA.eno.Le5zes7ygdCFNrIOY3S4q',_binary '\0',0,NULL,'2026-12-04 20:00:51','admin',_binary '','2026-12-04 16:08:04');
/*!40000 ALTER TABLE `usuario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `vehiculo`
--

DROP TABLE IF EXISTS `vehiculo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `vehiculo` (
  `codigo` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(85) NOT NULL,
  `placa` varchar(20) NOT NULL,
  `habilitado` bit(1) NOT NULL DEFAULT b'1',
  `fecha_creacion` datetime DEFAULT NULL,
  PRIMARY KEY (`codigo`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `vehiculo`
--

LOCK TABLES `vehiculo` WRITE;
/*!40000 ALTER TABLE `vehiculo` DISABLE KEYS */;
INSERT INTO `vehiculo` VALUES (1,'MOTOR NEGRO YAMAJA MODELO GM','521421',_binary '','2026-10-30 14:19:20'),(2,'PASOLA ELECTRICA YAMAHA','52142',_binary '','2026-10-30 14:37:13');
/*!40000 ALTER TABLE `vehiculo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'db_colmadom'
--

--
-- Dumping routines for database 'db_colmadom'
--
/*!50003 DROP FUNCTION IF EXISTS `BALANCE_PENDIENTE_FACT_COMPRA` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` FUNCTION `BALANCE_PENDIENTE_FACT_COMPRA`( fact int ) RETURNS double(10,2)
    READS SQL DATA
BEGIN 

	declare total_fact  double(10,2) ; 
	declare balance_pendiente  double(10,2) ; 
    declare total_pago  double(10,2) ; 
    
    set  total_pago=PAGO_FACT_COMPRA(fact);

   SELECT    total into total_fact   FROM  factura_de_compra 
                        where  anulada=false
                         and codigo=fact ;
                         
set  balance_pendiente=total_fact-total_pago;
    
    RETURN    round(balance_pendiente,2)
    ; 
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP FUNCTION IF EXISTS `BALANCE_PENDIENTE_FACT_VENTA` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` FUNCTION `BALANCE_PENDIENTE_FACT_VENTA`(fact int) RETURNS double(10,2)
    READS SQL DATA
BEGIN
    DECLARE total_fact double(10,2);
    DECLARE total_dev double(10,2);
    DECLARE total_pago double(10,2);

    SET total_pago = PAGO_FACT_VENTA(fact);

    SELECT total, COALESCE(total_devuelto, 0) INTO total_fact, total_dev
    FROM factura_de_venta
    WHERE anulada = false AND codigo = fact;

    RETURN ROUND(total_fact - total_dev - total_pago, 2);
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP FUNCTION IF EXISTS `PAGO_FACT_COMPRA` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` FUNCTION `PAGO_FACT_COMPRA`( fact int ) RETURNS double(10,2)
    READS SQL DATA
BEGIN 
    declare total double(10,2) ; 
    set total = ( 
        SELECT ifnull(sum(d.total) ,0) as total 
        FROM recibo_de_egreso r 
        inner join detalle_recibo_de_egreso d on r.codigo=d.recibo_egreso
        where r.anulado=false and d.factura=fact 
    ) ; 
    RETURN total; 
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP FUNCTION IF EXISTS `PAGO_FACT_VENTA` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` FUNCTION `PAGO_FACT_VENTA`( fact int ) RETURNS double(10,2)
    READS SQL DATA
BEGIN 
    declare total double(10,2) ; 
    set total = ( 
        SELECT ifnull(sum(d.total) ,0) as total 
        FROM recibo_de_ingreso r 
        inner join detalle_recibo_de_ingreso d on r.codigo=d.recibo_ingreso 
        where r.anulado=false and d.factura=fact 
    ) ; 
    RETURN total; 
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-04 16:32:26
