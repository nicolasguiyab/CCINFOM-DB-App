CREATE DATABASE  IF NOT EXISTS `study_hub_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `study_hub_db`;
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: study_hub_db
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `admin`
--

DROP TABLE IF EXISTS `admin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin` (
  `AdminID` int NOT NULL AUTO_INCREMENT,
  `Username` varchar(50) NOT NULL,
  `PasswordHash` varchar(255) NOT NULL,
  `FullName` varchar(100) NOT NULL,
  `Email` varchar(100) NOT NULL,
  `IsActive` tinyint(1) NOT NULL DEFAULT '1',
  `CreatedAt` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`AdminID`),
  UNIQUE KEY `Username` (`Username`),
  UNIQUE KEY `Email` (`Email`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `customer`
--

DROP TABLE IF EXISTS `customer`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer` (
  `CustomerID` int NOT NULL AUTO_INCREMENT,
  `StudentID` varchar(30) DEFAULT NULL,
  `GovID` varchar(50) DEFAULT NULL,
  `IDType` varchar(50) DEFAULT NULL,
  `FirstName` varchar(100) NOT NULL,
  `LastName` varchar(100) NOT NULL,
  `Email` varchar(150) NOT NULL,
  `MobileNumber` varchar(20) DEFAULT NULL,
  `University` varchar(150) DEFAULT NULL,
  `StreetAddress` varchar(255) DEFAULT NULL,
  `City` varchar(100) DEFAULT NULL,
  `CustomerType` varchar(20) NOT NULL DEFAULT 'Regular',
  `PasswordHash` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`CustomerID`),
  UNIQUE KEY `Email` (`Email`),
  UNIQUE KEY `StudentID` (`StudentID`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `expense`
--

DROP TABLE IF EXISTS `expense`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expense` (
  `ExpenseID` int NOT NULL AUTO_INCREMENT,
  `CustomerID` int DEFAULT NULL,
  `BranchID` int NOT NULL,
  `TransactionType` enum('Income','Expense') NOT NULL,
  `BookingID` int DEFAULT NULL,
  `ExpenseType` varchar(100) NOT NULL,
  `ExpenseDate` date NOT NULL,
  `Amount` decimal(10,2) NOT NULL,
  `Description` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`ExpenseID`),
  UNIQUE KEY `uq_expense_booking` (`BookingID`),
  KEY `fk_expense_branch` (`BranchID`),
  KEY `fk_expense_customer` (`CustomerID`),
  CONSTRAINT `fk_expense_booking` FOREIGN KEY (`BookingID`) REFERENCES `reservation` (`BookingID`),
  CONSTRAINT `fk_expense_branch` FOREIGN KEY (`BranchID`) REFERENCES `hubbranch` (`BranchID`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_expense_customer` FOREIGN KEY (`CustomerID`) REFERENCES `customer` (`CustomerID`),
  CONSTRAINT `chk_expense_amount` CHECK ((`Amount` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `expense_backup`
--

DROP TABLE IF EXISTS `expense_backup`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expense_backup` (
  `ExpenseID` int NOT NULL DEFAULT '0',
  `CustomerID` int NOT NULL,
  `BranchID` int NOT NULL,
  `BookingID` int DEFAULT NULL,
  `ExpenseType` varchar(100) NOT NULL,
  `ExpenseDate` date NOT NULL,
  `Amount` decimal(10,2) NOT NULL,
  `Description` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `hubbranch`
--

DROP TABLE IF EXISTS `hubbranch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hubbranch` (
  `BranchID` int NOT NULL AUTO_INCREMENT,
  `BranchName` varchar(100) NOT NULL,
  `Address` varchar(255) NOT NULL,
  `City` varchar(100) NOT NULL,
  `ContactNumber` varchar(20) DEFAULT NULL,
  `OperatingHoursOpen` time NOT NULL,
  `OperatingHoursClose` time NOT NULL,
  PRIMARY KEY (`BranchID`),
  UNIQUE KEY `uq_branch_name` (`BranchName`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `reservation`
--

DROP TABLE IF EXISTS `reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reservation` (
  `BookingID` int NOT NULL AUTO_INCREMENT,
  `CustomerID` int NOT NULL,
  `SpaceID` int NOT NULL,
  `BookingDate` date NOT NULL,
  `StartTime` time NOT NULL,
  `EndTime` time NOT NULL,
  `BookingStatus` enum('Pending','Confirmed','CheckedIn','Completed','Cancelled','Expired') NOT NULL DEFAULT 'Pending',
  `HourlyRateAtBooking` decimal(10,2) NOT NULL,
  `TotalPrice` decimal(10,2) NOT NULL,
  `CreateAt` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `PaymentStatus` enum('Unpaid','Paid','Refunded') NOT NULL DEFAULT 'Unpaid',
  PRIMARY KEY (`BookingID`),
  KEY `fk_reservation_customer` (`CustomerID`),
  KEY `fk_reservation_space` (`SpaceID`),
  CONSTRAINT `fk_reservation_customer` FOREIGN KEY (`CustomerID`) REFERENCES `customer` (`CustomerID`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservation_space` FOREIGN KEY (`SpaceID`) REFERENCES `studyspace` (`SpaceID`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_reservation_price` CHECK (((`HourlyRateAtBooking` >= 0) and (`TotalPrice` >= 0))),
  CONSTRAINT `chk_reservation_time` CHECK ((`EndTime` > `StartTime`))
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `studyspace`
--

DROP TABLE IF EXISTS `studyspace`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `studyspace` (
  `SpaceID` int NOT NULL AUTO_INCREMENT,
  `BranchID` int NOT NULL,
  `SpaceType` enum('Desk','Meeting Room','Cubicle') NOT NULL,
  `Capacity` int NOT NULL,
  `HourlyRate` decimal(10,2) NOT NULL,
  `DiscountPercent` decimal(5,2) NOT NULL DEFAULT '0.00',
  `Amenities` text,
  `SpaceStatus` enum('Available','Occupied','Under Maintenance') NOT NULL DEFAULT 'Available',
  PRIMARY KEY (`SpaceID`),
  KEY `fk_space_branch` (`BranchID`),
  CONSTRAINT `fk_space_branch` FOREIGN KEY (`BranchID`) REFERENCES `hubbranch` (`BranchID`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_discount` CHECK ((`DiscountPercent` between 0 and 100)),
  CONSTRAINT `chk_hourly_rate` CHECK ((`HourlyRate` >= 0)),
  CONSTRAINT `chk_space_capacity` CHECK ((`Capacity` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-30 23:10:32
