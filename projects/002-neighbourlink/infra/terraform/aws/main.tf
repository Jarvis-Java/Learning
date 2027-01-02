terraform {
 required_version = ">= 1.6.0"
 required_providers { aws = { source = "hashicorp/aws", version = "~> 5.0" } }
}
variable "region" { type=string; default="ap-south-1" }
provider "aws" { region=var.region }
# Reviewed deployment modules are intentionally not instantiated in this review build.
