output "instance_id" {
  description = "Aegis EC2 instance ID"
  value       = aws_instance.aegis.id
}

output "public_ip" {
  description = "Aegis Elastic IP address"
  value       = aws_eip.aegis.public_ip
}

output "public_dns" {
  description = "EC2 public DNS hostname"
  value       = aws_instance.aegis.public_dns
}

output "deployment_url" {
  description = "Planned HTTP application URL"
  value       = "http://${aws_eip.aegis.public_ip}"
}

output "ssh_command" {
  description = "SSH command to connect to the server"
  value       = "ssh ubuntu@${aws_eip.aegis.public_ip}"
}

output "vpc_id" {
  description = "Aegis VPC ID"
  value       = aws_vpc.aegis.id
}

output "security_group_id" {
  description = "Aegis security group ID"
  value       = aws_security_group.aegis.id
}
