provider "aws" {
  region  = var.aws_region
  profile = var.aws_profile

  default_tags {
    tags = {
      Project     = "Aegis-SOA"
      Environment = "Demo"
      ManagedBy   = "Terraform"
    }
  }
}

data "aws_caller_identity" "current" {}

resource "terraform_data" "identity_guard" {
  lifecycle {
    precondition {
      condition     = endswith(data.aws_caller_identity.current.arn, ":user/aegis-terraform")
      error_message = "Authenticate as aegis-terraform before deploying."
    }
  }
}
