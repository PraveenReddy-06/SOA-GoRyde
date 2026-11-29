variable "region" {
  type    = string
  default = "ap-south-1"
}
variable "instance_type" {
  type        = string
  default     = "t3.large" # 6 JVMs + MySQL need ~6-8 GB RAM
}
variable "public_key_path" {
  type    = string
  default = "~/.ssh/id_rsa.pub"
}
variable "my_ip_cidr" {
  type        = string
  description = "Your public IP, e.g. 203.0.113.5/32"
}
variable "repo_url" {
  type    = string
  default = "https://github.com/PraveenReddy-06/SOA-GoRyde.git"
}
variable "jwt_secret" {
  type      = string
  sensitive = true
}
variable "db_password" {
  type      = string
  sensitive = true
}
