terraform {
  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 3.90"
    }
  }
  # State stored in Azure Storage — shared across team (HMCTS standard)
  backend "azurerm" {
    resource_group_name  = "hmcts-terraform-state"
    storage_account_name = "hmctstfstate"
    container_name       = "tfstate"
    key                  = "case-tracking-service.tfstate"
  }
}

provider "azurerm" {
  features {}
}

variable "env" {
  description = "Environment: sandbox, aat, prod"
  type        = string
}

variable "location" {
  default = "UK South"
}

locals {
  name_prefix = "case-tracking-${var.env}"
}

# Resource group
resource "azurerm_resource_group" "rg" {
  name     = "${local.name_prefix}-rg"
  location = var.location
  tags = {
    application = "case-tracking-service"
    environment = var.env
    team        = "DTS"
  }
}

# PostgreSQL Flexible Server — managed Azure database
resource "azurerm_postgresql_flexible_server" "postgres" {
  name                   = "${local.name_prefix}-postgres"
  resource_group_name    = azurerm_resource_group.rg.name
  location               = azurerm_resource_group.rg.location
  version                = "16"
  administrator_login    = "hmcts_admin"
  administrator_password = var.db_password  # injected via pipeline, never in Git
  sku_name               = var.env == "prod" ? "GP_Standard_D4s_v3" : "B_Standard_B1ms"
  storage_mb             = 32768
  backup_retention_days  = 35
  geo_redundant_backup_enabled = var.env == "prod"

  maintenance_window {
    day_of_week  = 0  # Sunday
    start_hour   = 2
    start_minute = 0
  }
}

resource "azurerm_postgresql_flexible_server_database" "db" {
  name      = "casetracking"
  server_id = azurerm_postgresql_flexible_server.postgres.id
  charset   = "UTF8"
  collation = "en_GB.utf8"
}

# Redis Cache — session state and API caching
resource "azurerm_redis_cache" "redis" {
  name                = "${local.name_prefix}-redis"
  resource_group_name = azurerm_resource_group.rg.name
  location            = azurerm_resource_group.rg.location
  capacity            = var.env == "prod" ? 2 : 0
  family              = var.env == "prod" ? "C" : "C"
  sku_name            = var.env == "prod" ? "Standard" : "Basic"
  enable_non_ssl_port = false
  minimum_tls_version = "1.2"
}

# Store secrets in Key Vault — referenced by Helm chart CSI driver
resource "azurerm_key_vault_secret" "postgres_password" {
  name         = "postgres-password"
  value        = var.db_password
  key_vault_id = data.azurerm_key_vault.kv.id
}

resource "azurerm_key_vault_secret" "redis_password" {
  name         = "redis-password"
  value        = azurerm_redis_cache.redis.primary_access_key
  key_vault_id = data.azurerm_key_vault.kv.id
}

data "azurerm_key_vault" "kv" {
  name                = "case-tracking-${var.env}-kv"
  resource_group_name = azurerm_resource_group.rg.name
}

output "postgres_host" {
  value = azurerm_postgresql_flexible_server.postgres.fqdn
}

output "redis_host" {
  value = azurerm_redis_cache.redis.hostname
}
