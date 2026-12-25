terraform {
  required_version = ">= 1.6.0"
  required_providers {
    google = { source = "hashicorp/google", version = "~> 6.0" }
  }
}
variable "project_id" { type = string }
variable "region" { type = string; default = "asia-south1" }
provider "google" { project = var.project_id; region = var.region }
# Intentionally no resources until network, IAM, database and cost assumptions are reviewed.
