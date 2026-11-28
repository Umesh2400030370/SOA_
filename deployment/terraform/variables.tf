variable "aws_region" {
  description = "AWS deployment region"
  type        = string
  default     = "ap-south-1"
}

variable "aws_profile" {
  description = "AWS CLI authentication profile"
  type        = string
  default     = "aegis-terraform"
}

variable "project_name" {
  description = "Project resource naming prefix"
  type        = string
  default     = "aegis-soa"
}

variable "instance_type" {
  description = "EC2 instance type"
  type        = string
  default     = "t3.large"
}

variable "root_volume_size" {
  description = "EC2 root storage size in GB"
  type        = number
  default     = 30
}

variable "vpc_cidr" {
  description = "VPC CIDR block"
  type        = string
  default     = "10.0.0.0/16"
}

variable "subnet_cidr" {
  description = "Public subnet CIDR block"
  type        = string
  default     = "10.0.1.0/24"
}

variable "ssh_allowed_cidr" {
  description = "Trusted IPv4 CIDR for SSH access"
  type        = string

  validation {
    condition = (
      can(cidrnetmask(var.ssh_allowed_cidr)) &&
      endswith(var.ssh_allowed_cidr, "/32")
    )
    error_message = "Provide a single trusted IPv4 address with /32."
  }
}

variable "ssh_public_key_path" {
  description = "Path to the SSH public key"
  type        = string
}
